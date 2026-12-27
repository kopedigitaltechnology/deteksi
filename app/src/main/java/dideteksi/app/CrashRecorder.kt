package dideteksi.app

import android.content.Context
import android.os.Process

/**
 * Jaring pengaman untuk crash yang TIDAK tertangkap try-catch biasa di MainActivity.onCreate:
 * yaitu crash yang terjadi SETELAH onCreate selesai, misalnya saat Compose menggambar frame
 * pertamanya (itu berjalan asinkron lewat Choreographer, di luar stack try-catch onCreate),
 * atau crash di thread lain mana pun. Dicatat ke SharedPreferences saat crash terjadi, lalu
 * ditampilkan di layar pada PELUNCURAN BERIKUTNYA — karena prosesnya sendiri sudah pasti
 * dihentikan sistem saat itu juga, tidak sempat menampilkan apa-apa di peluncuran yang sama.
 */
object CrashRecorder {
    private const val PREFS = "crash_recorder"
    private const val KEY = "last_crash"

    fun install(ctx: Context) {
        val appCtx = ctx.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val text = buildString {
                    append(throwable::class.qualifiedName ?: throwable.toString())
                    append('\n')
                    append(throwable.message ?: "(tanpa pesan)")
                    append('\n')
                    throwable.stackTrace.take(12).forEach { append("  at $it\n") }
                }
                // commit() (bukan apply()) sengaja dipakai: harus benar-benar tersimpan ke disk
                // SEBELUM proses dimatikan baris di bawah, apply() yang asinkron bisa kalah cepat.
                appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, text).commit()
            }
            if (previous != null) previous.uncaughtException(thread, throwable)
            else Process.killProcess(Process.myPid())
        }
    }

    fun consumeLastCrash(ctx: Context): String? {
        val prefs = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val text = prefs.getString(KEY, null)
        if (text != null) prefs.edit().remove(KEY).apply()
        return text
    }
}
