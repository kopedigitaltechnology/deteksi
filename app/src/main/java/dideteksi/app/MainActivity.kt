package dideteksi.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.WindowCompat
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    lateinit var state: AppState
        private set
    private var rewardAds: RewardAdManager? = null

    private var wantVideo = false

    private val gallery = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.data?.let { state.selectMedia(it) }
    }

    private val permission = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.any { it.value && it.key != android.Manifest.permission.ACCESS_MEDIA_LOCATION }) {
            val base = if (wantVideo) android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                else android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            runCatching { gallery.launch(Intent(Intent.ACTION_PICK, base)) }.onFailure { state.toast = "Galeri tidak ditemukan." }
        } else state.toast = "Izin ditolak. Aktifkan di Pengaturan aplikasi."
    }

    fun openGallery(video: Boolean) {
        wantVideo = video
        val p = if (android.os.Build.VERSION.SDK_INT >= 33)
            arrayOf(android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VIDEO)
        else arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        permission.launch(if (android.os.Build.VERSION.SDK_INT >= 29) p + android.Manifest.permission.ACCESS_MEDIA_LOCATION else p)
    }

    private val saver = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val dest = r.data?.data
        val f = state.outFile
        if (dest == null || f == null) { state.onExportDone(false); return@registerForActivityResult }
        thread {
            val ok = runCatching {
                contentResolver.openOutputStream(dest)!!.use { o ->
                    f.inputStream().use { i ->
                        val b = ByteArray(65536); var done = 0L; var last = -1
                        while (true) {
                            val n = i.read(b); if (n < 0) break
                            o.write(b, 0, n); done += n
                            val p = (done * 100 / f.length().coerceAtLeast(1)).toInt()
                            if (p != last) { last = p; state.onExportProgress(p) }
                        }
                    }
                }
            }.isSuccess
            state.onExportDone(ok)
        }
    }

    fun pickMedia() { state.askPick = true }

    fun saveAs(name: String, mime: String) = saver.launch(
        Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, name)
    )

    fun openExternally(u: Uri, mime: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(u, mime)) }
    fun openWebsite() = runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://kopedigitaltechnology.my.id"))) }

    fun watchAdNow(onResult: (ok: Boolean, diamonds: Long, message: String) -> Unit) {
        val ads = rewardAds
        if (ads == null) onResult(false, state.ledger.diamonds(), "Iklan tidak tersedia.") else ads.showAd(onResult)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Dipasang paling awal, sebelum apa pun lain: menangkap crash di thread mana pun,
        // termasuk yang terjadi SETELAH onCreate selesai (misalnya saat Compose baru mulai
        // menggambar frame pertama lewat Choreographer) — try-catch biasa di bawah tidak bisa
        // menangkap itu karena sudah di luar stack onCreate saat itu terjadi.
        CrashRecorder.install(this)
        val lastCrash = CrashRecorder.consumeLastCrash(this)
        if (lastCrash != null) {
            setContent { AppTheme(dark = true) { CrashDiagnosisTextScreen(lastCrash) { recreate() } } }
            return
        }

        // Jaring pengaman kedua: kalau ADA SAJA yang gagal tak terduga SECARA LANGSUNG di sini
        // (termasuk hal yang belum kepikiran saat ini), tampilkan layarnya alih-alih force-close
        // diam-diam yang tidak bisa didiagnosis dari screenshot/video.
        try {
            onCreateInner()
        } catch (t: Throwable) {
            setContent { AppTheme(dark = true) { CrashDiagnosisScreen(t) { finishAffinity() } } }
        }
    }

    private fun onCreateInner() {
        val status = Security.evaluate(this)

        // Ikon status/navigation bar terang di atas latar gelap. Diset eksplisit (bukan
        // dibiarkan default) karena Android 15+ (targetSdk 35) memaksa mode edge-to-edge;
        // tanpa ini ikon bisa jadi gelap-di-atas-gelap dan tidak terlihat saat pertama dibuka.
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = false

        // Sertifikat penandatanganan tidak cocok dengan yang diharapkan: ini bisa berarti APK
        // dikemas ulang pihak lain, TAPI dalam praktik jauh lebih sering berarti GitHub Secrets
        // (keystore) dan EXPECTED_SIG_SHA256 di build.gradle belum sinkron. Tampilkan kedua
        // sidik jari supaya gampang dicocokkan, bukan menutup paksa tanpa keterangan: menolak
        // menjalankan fitur apa pun sudah cukup menghentikan APK yang memang dikemas ulang,
        // tanpa membuat developer sendiri buta saat salah konfigurasi.
        if (!status.signatureOk) {
            setContent {
                AppTheme(dark = true) {
                    SignatureMismatchScreen(expected = BuildConfig.EXPECTED_SIG_SHA256, actual = status.actualSigSha256) {
                        finishAffinity()
                    }
                }
            }
            return
        }

        // Root atau alat modifikasi memori terdeteksi -> jangan buka fitur apa pun, data
        // Diamond tidak boleh diandalkan di perangkat seperti ini.
        if (status.rooted || status.gameGuardian) {
            setContent { AppTheme(dark = true) { SecurityScreen(rooted = status.rooted) { finishAffinity() } } }
            return
        }

        state = AppState(this)
        rewardAds = RewardAdManager(this, state.ledger)
        setContent { AppTheme(dark = state.dark) { AppRoot(state) } }
        // Consent (UMP) -> inisialisasi Mobile Ads SDK -> preload rewarded ad, di luar jalur render media.
        rewardAds?.init {}
    }
}
