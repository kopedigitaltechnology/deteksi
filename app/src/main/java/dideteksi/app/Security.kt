package dideteksi.app

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Hasil evaluasi keamanan perangkat/instalasi, dicek sekali saat onCreate.
 *
 * - signatureOk=false  -> build ini ditandatangani oleh sertifikat LAIN (bukan rilis asli),
 *   artinya sumber/APK sudah dikemas ulang pihak lain. MainActivity menutup paksa aplikasi
 *   berulang kali untuk kasus ini (lihat MainActivity.onCreate).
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
data class SecurityStatus(val signatureOk: Boolean, val rooted: Boolean, val gameGuardian: Boolean)

object Security {

    fun evaluate(ctx: Context): SecurityStatus {
        // Semua pengecekan dilewati di build debug (keystore debug pasti beda dari rilis,
        // dan banyak emulator/dev-device "ter-root" secara wajar) supaya developer tidak
        // ikut terkunci saat mencoba aplikasinya sendiri. Build rilis (yang dipakai pengguna
        // akhir lewat GitHub Actions) selalu BuildConfig.DEBUG == false.
        if (BuildConfig.DEBUG) return SecurityStatus(true, false, false)
        return SecurityStatus(
            signatureOk = verifySignature(ctx),
            rooted = isRooted(ctx),
            gameGuardian = isGameGuardianPresent(ctx)
        )
    }

    private fun digestHex(bytes: ByteArray): String {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        return d.joinToString("") { "%02x".format(it) }
    }

    /** Anti re-pack: tolak kalau sertifikat penandatanganan bukan sertifikat rilis resmi. */
    private fun verifySignature(ctx: Context): Boolean = runCatching {
        val pm = ctx.packageManager
        val sha256 = if (Build.VERSION.SDK_INT >= 28) {
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signer = info.signingInfo?.apkContentsSigners?.firstOrNull() ?: return false
            digestHex(signer.toByteArray())
        } else {
            @Suppress("DEPRECATION")
            val info = pm.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNATURES)
            @Suppress("DEPRECATION")
            val signer = info.signatures?.firstOrNull() ?: return false
            digestHex(signer.toByteArray())
        }
        sha256.equals(BuildConfig.EXPECTED_SIG_SHA256, ignoreCase = true)
    }.getOrDefault(false)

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

    private fun isRooted(ctx: Context): Boolean {
        if (Build.TAGS?.contains("test-keys") == true) return true
        if (ROOT_PATHS.any { File(it).exists() }) return true
        if (ROOT_PACKAGES.any { isPackageInstalled(ctx, it) }) return true
        val suOnPath = runCatching {
            Runtime.getRuntime().exec(arrayOf("which", "su")).inputStream.bufferedReader().readLine() != null
        }.getOrDefault(false)
        if (suOnPath) return true
        return runCatching { File("/system").canWrite() || File("/system/system").canWrite() }.getOrDefault(false)
    }

    private val GG_PACKAGES = listOf("org.gameguardian", "org.ggbox", "catch_.me.if.you.can", "com.gg.gameguardian")
    private val SUSPICIOUS_MAP_TOKENS = listOf("gameguardian", "gg_mem", "frida", "xposed", "substrate", "re.frida.server")

    private fun isGameGuardianPresent(ctx: Context): Boolean {
        if (GG_PACKAGES.any { isPackageInstalled(ctx, it) }) return true
        // pustaka yang disuntikkan alat modifikasi memori/hook biasanya tampak di maps proses sendiri
        val mapsHit = runCatching {
            File("/proc/self/maps").readLines().any { line ->
                val l = line.lowercase()
                SUSPICIOUS_MAP_TOKENS.any { t -> l.contains(t) }
            }
        }.getOrDefault(false)
        if (mapsHit) return true
        // port default server Frida (dipakai juga oleh sejumlah alat modifikasi memori berbasis hook)
        val fridaPort = runCatching {
            Socket().use { s -> s.connect(InetSocketAddress("127.0.0.1", 27042), 150); true }
        }.getOrDefault(false)
        if (fridaPort) return true
        return Debug.isDebuggerConnected()
    }
}
