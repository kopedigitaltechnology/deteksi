package dideteksi.app

import android.app.Activity
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.UUID

/**
 * Pembungkus Google Mobile Ads SDK (resmi) untuk Rewarded Ads + User Messaging Platform (UMP)
 * untuk consent. TIDAK ADA mekanisme di sini yang menganggap iklan "berhasil" hanya karena
 * tombol ditekan — Diamond hanya ditambahkan lewat DiamondLedger.grantReward(token), yang HANYA
 * dipanggil dari callback onUserEarnedReward resmi SDK (lihat showAd()).
 */
class RewardAdManager(private val activity: Activity, private val ledger: DiamondLedger) {

    companion object {
        private const val TAG = "RewardAdManager"
        // Ganti ke Ad Unit ID TEST resmi Google selama development; ganti ke ID produksi
        // (dari brief: ca-app-pub-2548399600558717/7354107649) sebelum rilis ke Play Store.
        // ID test resmi Google untuk Rewarded Ads Android (aman dipakai siapa saja, tidak
        // menghasilkan pendapatan nyata): ca-app-pub-3940256099942544/5224354917
        private const val TEST_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
        private const val PROD_AD_UNIT_ID = "ca-app-pub-2548399600558717/7354107649"
    }

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false
    private var waiting: ((Boolean) -> Unit)? = null
    private var lastCode = 0
    private var consentInfo: ConsentInformation? = null

    private val adUnitId: String
        get() = if (BuildConfig.TEST_ADS) TEST_AD_UNIT_ID else PROD_AD_UNIT_ID

    /** Panggil sekali di onCreate Activity. Mengurus consent (UMP) dulu, baru inisialisasi SDK iklan. */
    fun init(onReady: () -> Unit) {
        val params = ConsentRequestParameters.Builder()
        if (BuildConfig.DEBUG) {
            // Hanya untuk device uji developer; jangan dipakai di build rilis.
            val debugSettings = ConsentDebugSettings.Builder(activity).build()
            params.setConsentDebugSettings(debugSettings)
        }
        val info = UserMessagingPlatform.getConsentInformation(activity)
        consentInfo = info
        info.requestConsentInfoUpdate(
            activity,
            params.build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) Log.w(TAG, "Consent form error: ${formError.message}")
                    // Lanjut inisialisasi SDK iklan terlepas dari hasil consent (SDK sendiri yang
                    // menyesuaikan jenis iklan -personalisasi/non-personalisasi- sesuai consent).
                    MobileAds.initialize(activity) {
                        onReady()
                        preload()
                    }
                }
            },
            { requestError ->
                Log.w(TAG, "Gagal mengambil info consent: ${requestError.message}")
                // Tanpa info consent (mis. tidak ada internet), tetap inisialisasi SDK supaya
                // app tidak macet; SDK akan default ke perilaku paling aman (non-personalized).
                MobileAds.initialize(activity) {
                    onReady()
                    preload()
                }
            }
        )
    }

    fun preload() {
        if (isLoading || rewardedAd != null) return
        isLoading = true
        RewardedAd.load(activity, adUnitId, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                isLoading = false
                rewardedAd = ad
                waiting?.also { waiting = null }?.invoke(true)
            }
            override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                isLoading = false
                rewardedAd = null
                lastCode = error.code
                waiting?.also { waiting = null }?.invoke(false)
                Log.w(TAG, "Gagal memuat rewarded ad: ${error.message}")
            }
        })
    }

    /**
     * onResult: ok=true DAN diamonds bertambah hanya kalau SDK benar-benar memanggil
     * onUserEarnedReward. Iklan ditutup sebelum selesai, gagal dimuat, atau gagal tampil
     * semua masuk ok=false, dan TIDAK ADA Diamond yang ditambahkan.
     */
    fun showAd(onResult: (ok: Boolean, diamonds: Long, message: String) -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            if (!ledger.rewardInfo().canWatch) { onResult(false, ledger.diamonds(), LIMIT_MSG); return }
            waiting = { ok -> if (ok) showAd(onResult) else onResult(false, ledger.diamonds(), "Gagal memuat iklan (kode $lastCode). Periksa internet.") }
            preload()
            return
        }
        val info = ledger.rewardInfo()
        if (!info.canWatch) {
            val reason = when {
                !info.integrityOk -> "Data Diamond tidak valid, tidak bisa menambah reward."
                info.cooldownMsRemaining > 0 -> "Masih cooldown."
                else -> LIMIT_MSG
            }
            onResult(false, info.diamonds, reason)
            return
        }

        // token unik per tayangan: dipakai DiamondLedger untuk menolak callback ganda.
        val token = UUID.randomUUID().toString()
        var earned = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                preload()
                if (earned) {
                    val granted = ledger.grantReward(token)
                    val d = ledger.diamonds()
                    if (granted) onResult(true, d, "Reward diterima.")
                    else onResult(false, d, "Reward ditolak (cooldown/batas harian/integritas).")
                } else {
                    onResult(false, ledger.diamonds(), "Iklan ditutup sebelum selesai. Tidak ada Diamond ditambahkan.")
                }
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                preload()
                onResult(false, ledger.diamonds(), "Gagal menampilkan iklan: ${error.message}")
            }
        }

        ad.show(activity) { _ ->
            // onUserEarnedReward resmi dari SDK — ini satu-satunya sinyal yang dipercaya.
            earned = true
        }
    }
}
