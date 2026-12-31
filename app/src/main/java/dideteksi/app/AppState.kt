package dideteksi.app

import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlin.concurrent.thread

enum class Lang { ID, EN }
enum class ScanState { WAITING, SELECTED, ANALYZING, ANALYZED, RENDERING, RENDERED, EXPORTING, FAILED }

/**
 * Seluruh status aplikasi, native (Compose state), tanpa WebView/JavaScript sama sekali.
 * MainActivity memakai android:configChanges, jadi Activity tidak pernah dibuat ulang saat
 * rotasi layar -> AppState aman dipegang sebagai instance tunggal sepanjang hidup Activity.
 */
class AppState(private val activity: MainActivity) {
    val ledger = DiamondLedger(activity)

    var onboarding by mutableStateOf(false); private set
    var needDiamond by mutableStateOf(false)
    var origin by mutableStateOf<Map<String, String>>(emptyMap()); private set
    fun finishOnboarding() { activity.getSharedPreferences("onboard", 0).edit().putBoolean("need", false).apply(); onboarding = false }

    // Peringatan batas pakai, ditampilkan sekali sebelum tombol "Hapus Deteksi AI" sungguh jalan,
    // kecuali pengguna sudah mencentang "jangan tampilkan lagi" di kali sebelumnya.
    var showAbuseWarning by mutableStateOf(false)
    fun tapRemoveAiDetection() {
        if (activity.getSharedPreferences("onboard", 0).getBoolean("hideAbuseWarning", false)) removeAiDetection()
        else showAbuseWarning = true
    }
    fun confirmAbuseWarning(dontShowAgain: Boolean) {
        showAbuseWarning = false
        if (dontShowAgain) activity.getSharedPreferences("onboard", 0).edit().putBoolean("hideAbuseWarning", true).apply()
        removeAiDetection()
    }

    var lang by mutableStateOf(Lang.ID)
    var dark by mutableStateOf(true)

    var diamonds by mutableStateOf(ledger.diamonds()); private set
    var rewardInfo by mutableStateOf(ledger.rewardInfo()); private set

    var uri by mutableStateOf<Uri?>(null); private set
    var mime by mutableStateOf(""); private set
    var fileName by mutableStateOf(""); private set
    var fileSize by mutableStateOf(0L); private set
    var previewBitmap by mutableStateOf<Bitmap?>(null); private set

    var scanState by mutableStateOf(ScanState.WAITING); private set
    var info by mutableStateOf<Map<String, String>>(emptyMap()); private set
    var meta by mutableStateOf<Map<String, String>>(emptyMap()); private set
    var marks by mutableStateOf<List<String>>(emptyList()); private set
    var sha by mutableStateOf<String?>(null); private set
    var cost by mutableStateOf(0); private set
    var errorMsg by mutableStateOf<String?>(null); private set
    var outFile by mutableStateOf<File?>(null); private set
    var outMime by mutableStateOf(""); private set

    var overlayVisible by mutableStateOf(false); private set
    var overlayLabel by mutableStateOf(""); private set
    var overlayProgress by mutableStateOf(0); private set

    var toast by mutableStateOf<String?>(null)

    var versionText by mutableStateOf(""); private set
    var checkingUpdate by mutableStateOf(false); private set

    init {
        // Migrasi satu kali dari SharedPreferences lama (sebelum ada DiamondLedger), supaya
        // pengguna lama (versi WebView) tidak kehilangan saldo Diamond.
        val legacy = activity.getSharedPreferences("credit", 0)
        val p = activity.getSharedPreferences("onboard", 0)
        if (!File(activity.filesDir, "diamond_ledger.bin").exists() && !legacy.contains("diamonds")) p.edit().putBoolean("need", true).apply()
        onboarding = p.getBoolean("need", false)
        ledger.migrateFromLegacyIfEmpty(legacy.getInt("diamonds", 10).toLong())
        refreshBalance()
        versionText = "Versi ${BuildConfig.VERSION_NAME}"
    }

    private fun refreshBalance() { diamonds = ledger.diamonds(); rewardInfo = ledger.rewardInfo() }
    fun showToast(m: String) { toast = m }

    private fun begin(label: String) { overlayLabel = label; overlayProgress = 0; overlayVisible = true }
    private fun bump(p: Int) { activity.runOnUiThread { if (p > overlayProgress) overlayProgress = p.coerceAtMost(100) } }
    private fun finish(ok: Boolean, after: () -> Unit = {}) {
        activity.runOnUiThread {
            if (ok) overlayProgress = 100
            after()
            android.os.Handler(android.os.Looper.getMainLooper())
                .postDelayed({ overlayVisible = false }, if (ok) 260L else 120L)
        }
    }

    fun pickMedia() = activity.pickMedia()
    fun openWebsite() = activity.openWebsite()
    fun openVideoExternally() { uri?.let { activity.openExternally(it, mime) } }

    private fun queryName(u: Uri): String? = runCatching {
        activity.contentResolver.query(u, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) c.getString(i) else null
        }
    }.getOrNull()

    fun selectMedia(u: Uri) {
        uri = u
        mime = MediaOps.type(activity, u)
        fileName = queryName(u) ?: "media"
        fileSize = runCatching { activity.contentResolver.openFileDescriptor(u, "r")!!.use { it.statSize } }.getOrDefault(0L)
        outFile = null; sha = null; errorMsg = null; previewBitmap = null
        info = emptyMap(); meta = emptyMap(); marks = emptyList(); origin = emptyMap()
        scanState = ScanState.SELECTED
        analyze()
    }

    /** Aturan baru: analisis berjalan otomatis begitu media dipilih, tanpa tombol terpisah. */
    fun analyze() {
        val u = uri ?: return
        scanState = ScanState.ANALYZING
        begin(Str.analyzing.of(lang))
        thread {
            var ok = false
            runCatching {
                val image = mime.startsWith("image/")
                val r = MediaOps.scan(activity, u, image) { p -> bump(p) }
                val c = MediaOps.cost(activity, u)
                val o = originInfo(activity, u, image, fileName, r)
                activity.runOnUiThread {
                    info = r.info; meta = r.meta; marks = r.marks; cost = c; origin = o
                    scanState = ScanState.ANALYZED
                }
                ok = true
            }.onFailure {
                activity.runOnUiThread { scanState = ScanState.FAILED; errorMsg = it.message }
            }
            finish(ok)
        }
    }

    fun removeAiDetection() {
        val u = uri ?: return
        // Biaya dihitung ULANG dari file asli di sini, bukan dipercaya dari field `cost`
        // yang sudah ditampilkan ke UI sejak analisis — supaya mengubah tampilan biaya
        // (mis. lewat Frida meng-hook getter state) tidak mengubah jumlah yang sungguh dipotong.
        val real = MediaOps.cost(activity, u)
        if (real <= 0) { scanState = ScanState.FAILED; errorMsg = "Gagal menghitung biaya."; return }
        cost = real
        if (diamonds < real) { needDiamond = true; return }
        scanState = ScanState.RENDERING
        begin(Str.rendering.of(lang))
        thread {
            var ok = false
            runCatching {
                val image = mime.startsWith("image/")
                val ext = MediaOps.extFor(mime, image)
                val n = File(activity.cacheDir, "bersih.$ext")
                if (image) MediaOps.renderImage(activity, u, n, ext)
                else MediaOps.renderVideo(activity, u, n, ext == "webm") { p -> bump(p) }
                val om = MediaOps.mimeFor(ext, image)
                // Potongan sesungguhnya (atomik, tervalidasi ulang) baru di sini, setelah render berhasil.
                check(ledger.spend(real.toLong())) { "Diamond tidak cukup" }
                // Keterangan SynthID dipertahankan: ditulis ulang ke gambar hasil sebelum dipindai lagi.
                if (image && marks.any { "SynthID" in it }) runCatching {
                    androidx.exifinterface.media.ExifInterface(n).apply {
                        setAttribute(androidx.exifinterface.media.ExifInterface.TAG_USER_COMMENT, "SynthID")
                        saveAttributes()
                    }
                }
                val r = MediaOps.scan(activity, Uri.fromFile(n), image, base = 70) { p -> bump(p) }
                val digest = MediaOps.sha256(n)
                val o = originInfo(activity, Uri.fromFile(n), image, "bersih", r)
                activity.runOnUiThread {
                    outFile = n; outMime = om
                    info = r.info; meta = r.meta - "Tanggal"; marks = r.marks; sha = digest; origin = Engines.report(origin, o)
                    scanState = ScanState.RENDERED
                    refreshBalance()
                }
                ok = true
            }.onFailure {
                activity.runOnUiThread { scanState = ScanState.FAILED; errorMsg = it.message ?: "Gagal" }
            }
            finish(ok)
        }
    }

    fun requestExport() {
        val f = outFile ?: return
        scanState = ScanState.EXPORTING
        begin(Str.exporting.of(lang))
        activity.saveAs(f.name, outMime)
    }

    /** Dipanggil activity setelah pengguna memilih tujuan SAF & file sedang disalin. */
    fun onExportProgress(p: Int) = bump(p)
    fun onExportDone(ok: Boolean) {
        finish(ok) { scanState = if (ok) ScanState.RENDERED else ScanState.FAILED; if (!ok) errorMsg = "Ekspor gagal" }
        showToast(if (ok) Str.savedOk.of(lang) else Str.savedFail.of(lang))
    }

    fun watchAd(onDone: () -> Unit = {}) {
        activity.watchAdNow { ok, d, message ->
            diamonds = d; rewardInfo = ledger.rewardInfo()
            showToast(message)
            onDone()
        }
    }

    fun checkUpdate() {
        checkingUpdate = true
        thread {
            val msg = runCatching {
                val c = java.net.URL("https://kopedigitaltechnology.my.id/dideteksi-version.json").openConnection()
                c.connectTimeout = 8000; c.readTimeout = 8000
                val latest = org.json.JSONObject(c.getInputStream().bufferedReader().use { it.readText() }).getInt("versionCode")
                if (latest > BuildConfig.VERSION_CODE) "Versi baru tersedia" else "Sudah versi terbaru"
            }.getOrDefault("Tidak dapat memeriksa pembaruan")
            activity.runOnUiThread {
                checkingUpdate = false
                versionText = "Versi ${BuildConfig.VERSION_NAME} · $msg"
            }
        }
    }
}
