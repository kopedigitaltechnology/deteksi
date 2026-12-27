package dideteksi.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Hasil evaluasi keamanan perangkat/instalasi, dicek sekali saat onCreate.
 *
 * - signatureOk=false  -> sertifikat yang benar-benar menandatangani APK ini TIDAK cocok
 *   dengan BuildConfig.EXPECTED_SIG_SHA256. Ini terjadi baik kalau APK memang dikemas ulang
 *   pihak lain, MAUPUN kalau keystore di GitHub Secrets dan nilai EXPECTED_SIG_SHA256 di
 *   build.gradle tidak sinkron (salah satu baru diganti tapi yang lain belum). Supaya kasus
 *   kedua (salah konfigurasi sendiri) tidak membingungkan, MainActivity TIDAK silent-crash;
 *   ia menampilkan actualSigSha256 di layar supaya gampang dicocokkan dengan yang diharapkan.
 * - rooted / gameGuardian -> perangkat pengguna yang terdeteksi root atau memakai alat
 *   modifikasi memori. Aplikasi TIDAK force-close, tapi hanya menampilkan SecurityScreen
 *   dan menolak membuka fitur apa pun, supaya saldo Diamond tidak bisa dimanipulasi.
 *
 * BATASAN YANG SENGAJA TIDAK DITUTUPI (sama semangatnya dengan catatan di DiamondLedger.kt):
 * ini deteksi berbasis heuristik sisi-klien (tanda su/Magisk, properti build, pustaka yang
 * tersuntik di /proc/self/maps, port default Frida). Tidak ada deteksi sisi-klien yang bisa
 * 100% anti-root atau anti-modifikasi-memori; pengguna yang sangat mahir masih punya celah.
 * Tujuannya menghalangi mayoritas kasus umum, bukan klaim tidak bisa ditembus sama sekali.
 */
data class SecurityStatus(
    val signatureOk: Boolean,
    val actualSigSha256: String?,
    val rooted: Boolean,
    val gameGuardian: Boolean
)

object Security {

    fun evaluate(ctx: Context): SecurityStatus {
        // Semua pengecekan dilewati di build debug (keystore debug pasti beda dari rilis,
        // dan banyak emulator/dev-device "ter-root" secara wajar) supaya developer tidak
        // ikut terkunci saat mencoba aplikasinya sendiri. Build rilis (yang dipakai pengguna
        // akhir lewat GitHub Actions) selalu BuildConfig.DEBUG == false.
        if (BuildConfig.DEBUG) return SecurityStatus(true, null, false, false)
        val actual = actualSignatureSha256(ctx)
        return SecurityStatus(
            signatureOk = actual != null && actual.equals(BuildConfig.EXPECTED_SIG_SHA256, ignoreCase = true),
            actualSigSha256 = actual,
            // "Support semua tipe HP dan ROM" juga berarti: tidak boleh ada satupun pengecekan
            // di bawah yang bisa membuat aplikasi menggantung tanpa batas waktu di ROM yang
            // perilakunya di luar dugaan. Dibatasi 400ms per pengecekan; kalau belum selesai,
            // dianggap aman (false) dan aplikasi tetap lanjut dibuka secara normal.
            rooted = withTimeout(400L, default = false) { isRooted(ctx) },
            gameGuardian = withTimeout(400L, default = false) { isGameGuardianPresent(ctx) }
        )
    }

    /** Jalankan [block] di thread terpisah; kalau belum selesai dalam [timeoutMs], kembalikan [default]. */
    private fun <T> withTimeout(timeoutMs: Long, default: T, block: () -> T): T {
        var result = default
        val latch = CountDownLatch(1)
        val worker = Thread {
            result = runCatching(block).getOrDefault(default)
            latch.countDown()
        }
        worker.isDaemon = true // tidak menahan proses mati kalau sampai tertinggal berjalan
        worker.start()
        runCatching { latch.await(timeoutMs, TimeUnit.MILLISECONDS) }
        return result
    }

    private fun digestHex(bytes: ByteArray): String {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        return d.joinToString("") { "%02x".format(it) }
    }

    /** Sidik jari SHA-256 dari sertifikat yang BENAR-BENAR menandatangani APK yang sedang berjalan. */
    private fun actualSignatureSha256(ctx: Context): String? = runCatching {
        val pm = ctx.packageManager
        if (Build.VERSION.SDK_INT >= 28) {
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signer = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return null
            digestHex(signer.toByteArray())
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            val signer = info.signatures?.firstOrNull() ?: return null
            digestHex(signer.toByteArray())
        }
    }.getOrNull()

    private val ROOT_PACKAGES = listOf(
        "com.topjohnwu.magisk", "eu.chainfire.supersu", "com.noshufou.android.su",
        "com.koushikdutta.superuser", "com.thirdparty.superuser", "com.yellowes.su",
        "com.kingouser.com", "com.zachspong.temprootremovejb", "com.ramdroid.appquarantine",
        "me.weishu.exp"
    )
    private val ROOT_PATHS = listOf(
        "/system/app/Superuser.apk", "/sbin/su", "/system/bin/su", "/system/xbin/su",
        "/data/local/xbin/su", "/data/local/bin/su", "/system/sd/xbin/su",
        "/system/bin/failsafe/su", "/data/local/su", "/su/bin/su"
    )

    private fun isPackageInstalled(ctx: Context, pkg: String): Boolean = runCatching {
        ctx.packageManager.getPackageInfo(pkg, 0); true
    }.getOrDefault(false)

    // Setiap baris di bawah dibungkus runCatching SENDIRI-SENDIRI (bukan satu runCatching besar
    // di luar): sebagian ROM (MIUI/HyperOS dkk) melempar SecurityException untuk path tertentu
    // yang di ROM lain aman-aman saja. Kalau satu baris dibungkus bersama yang lain, satu ROM
    // aneh pada satu path bisa membatalkan seluruh pengecekan, bahkan — sebelum ini dibungkus
    // per-baris — sempat bikin seluruh aplikasi force-close saat baru dibuka (bukan cuma gagal
    // deteksi root-nya).
    private fun isRooted(ctx: Context): Boolean = runCatching {
        if (runCatching { Build.TAGS?.contains("test-keys") == true }.getOrDefault(false)) return@runCatching true
        if (ROOT_PATHS.any { p -> runCatching { File(p).exists() }.getOrDefault(false) }) return@runCatching true
        if (ROOT_PACKAGES.any { isPackageInstalled(ctx, it) }) return@runCatching true
        // Catatan: sebelumnya ada juga pengecekan lewat Runtime.exec("which su"). Dihapus —
        // menjalankan proses eksternal seperti itu bisa menggantung tanpa batas waktu di ROM
        // yang membatasi/menyandbox eksekusi shell, dan nilainya kecil karena jalur su yang
        // umum sudah tercakup oleh ROOT_PATHS di atas.
        runCatching { File("/system").canWrite() }.getOrDefault(false) ||
            runCatching { File("/system/system").canWrite() }.getOrDefault(false)
    }.getOrDefault(false)

    private val GG_PACKAGES = listOf("org.gameguardian", "org.ggbox", "catch_.me.if.you.can", "com.gg.gameguardian")
    private val SUSPICIOUS_MAP_TOKENS = listOf("gameguardian", "gg_mem", "frida", "xposed", "substrate", "re.frida.server")

    private fun isGameGuardianPresent(ctx: Context): Boolean = runCatching {
        if (GG_PACKAGES.any { isPackageInstalled(ctx, it) }) return@runCatching true
        // pustaka yang disuntikkan alat modifikasi memori/hook biasanya tampak di maps proses sendiri
        val mapsHit = runCatching {
            File("/proc/self/maps").readLines().any { line ->
                val l = line.lowercase()
                SUSPICIOUS_MAP_TOKENS.any { t -> l.contains(t) }
            }
        }.getOrDefault(false)
        if (mapsHit) return@runCatching true
        // port default server Frida (dipakai juga oleh sejumlah alat modifikasi memori berbasis hook)
        val fridaPort = runCatching {
            Socket().use { s -> s.connect(InetSocketAddress("127.0.0.1", 27042), 150); true }
        }.getOrDefault(false)
        if (fridaPort) return@runCatching true
        runCatching { Debug.isDebuggerConnected() }.getOrDefault(false)
    }.getOrDefault(false)
}
