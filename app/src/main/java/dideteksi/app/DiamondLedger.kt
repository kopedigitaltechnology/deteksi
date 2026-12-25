package dideteksi.app

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Calendar

/**
 * Buku-catatan Diamond tahan-rusak (tamper-evident).
 *
 * - Disimpan di internal private storage (context.filesDir) — BUKAN Android/data,
 *   dan BUKAN penyimpanan eksternal, sesuai larangan di brief.
 * - Setiap tulis ditandatangani HMAC-SHA256 dengan kunci dari Android Keystore
 *   (KeystoreKey.hmac) — kunci mentahnya tidak pernah ada di memori aplikasi
 *   maupun di file ini, karena Keystore memang tidak bisa mengekspor kuncinya.
 * - Tulis dilakukan atomik: tulis ke file sementara, baru rename menimpa file asli.
 *   Kalau aplikasi mati mendadak di tengah proses, file lama yang masih utuh yang
 *   tetap terbaca, tidak pernah ada file yang rusak separuh.
 *
 * BATASAN YANG SENGAJA TIDAK DITUTUPI (lihat juga brief poin 5 & 8):
 * - Ini mendeteksi FILE DIEDIT LANGSUNG (misal lewat file manager di HP ter-root).
 * - ini TIDAK bisa membuktikan "file ini belum pernah di-restore dari backup lama"
 *   tanpa verifikasi sisi server (SSV) — dan brief ini sengaja tanpa backend.
 * - Reset harian pakai kalender lokal perangkat: kalau jam maju/mundur BERSAMA
 *   reboot, ada celah kecil (lihat cooldownRemaining). Tidak diklaim 100% aman.
 */
class DiamondLedger(context: Context) {
    private val file = File(context.filesDir, "diamond_ledger.bin")
    private val tmp = File(context.filesDir, "diamond_ledger.bin.tmp")
    private val lock = Any()

    private data class State(
        val diamonds: Long,
        val dailyCount: Int,
        val dailyDayBucket: Long,       // "hari lokal" tempat dailyCount dihitung
        val cooldownEndElapsed: Long,   // target SystemClock.elapsedRealtime(); 0 = tidak cooldown
        val anchorElapsed: Long,        // elapsedRealtime() saat cooldown di-set (untuk deteksi reboot)
        val cooldownEndWallClock: Long, // fallback lintas-reboot
        val anchorWallClock: Long,      // wall clock saat cooldown di-set (untuk deteksi jam dimundurkan)
        val sequence: Long
    )

    @Volatile var integrityOk: Boolean = true
        private set

    private var state: State = load() ?: State(0, 0, dayBucket(), 0, 0, 0, 0, 0)

    private fun serialize(s: State): ByteArray {
        val b = ByteBuffer.allocate(64).order(ByteOrder.BIG_ENDIAN)
        b.putLong(s.diamonds); b.putLong(s.dailyCount.toLong()); b.putLong(s.dailyDayBucket)
        b.putLong(s.cooldownEndElapsed); b.putLong(s.anchorElapsed)
        b.putLong(s.cooldownEndWallClock); b.putLong(s.anchorWallClock); b.putLong(s.sequence)
        return b.array()
    }

    private fun load(): State? {
        return try {
            if (!file.exists()) { integrityOk = true; return null }
            val bytes = file.readBytes()
            if (bytes.size != 96) { integrityOk = false; return null } // 64 byte data + 32 byte tag HMAC-SHA256
            val body = bytes.copyOfRange(0, 64)
            val tag = bytes.copyOfRange(64, 96)
            val expected = KeystoreKey.hmac(body)
            if (!expected.contentEquals(tag)) { integrityOk = false; return null } // diedit paksa / tidak cocok
            val b = ByteBuffer.wrap(body).order(ByteOrder.BIG_ENDIAN)
            val s = State(b.long, b.long.toInt(), b.long, b.long, b.long, b.long, b.long, b.long)
            integrityOk = true
            s
        } catch (e: Throwable) { integrityOk = false; null }
    }

    private fun persist(s: State) {
        val next = s.copy(sequence = s.sequence + 1)
        val body = serialize(next)
        val tag = KeystoreKey.hmac(body)
        tmp.writeBytes(body + tag)
        if (!tmp.renameTo(file)) { tmp.delete(); error("Gagal menyimpan data Diamond") }
        state = next
    }

    private fun dayBucket(): Long {
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis / 86_400_000L
    }

    private fun rolloverIfNeeded() {
        val today = dayBucket()
        if (today > state.dailyDayBucket) persist(state.copy(dailyCount = 0, dailyDayBucket = today))
    }

    private fun cooldownRemaining(): Long {
        if (state.cooldownEndElapsed == 0L) return 0
        val nowElapsed = SystemClock.elapsedRealtime()
        return if (nowElapsed >= state.anchorElapsed) {
            // Sesi boot yang sama: elapsedRealtime kebal perubahan jam -> jalur paling tepercaya.
            state.cooldownEndElapsed - nowElapsed
        } else {
            // elapsedRealtime mundur hanya mungkin terjadi karena reboot -> jatuh ke wall-clock.
            val nowWall = System.currentTimeMillis()
            if (nowWall < state.anchorWallClock - 5_000) {
                // Jam disetel mundur signifikan: jangan beri keuntungan, anggap cooldown penuh lagi.
                state.cooldownEndWallClock - state.anchorWallClock
            } else {
                state.cooldownEndWallClock - nowWall
            }
        }
    }

    fun diamonds(): Long = synchronized(lock) { rolloverIfNeeded(); state.diamonds }

    fun spend(amount: Long): Boolean = synchronized(lock) {
        if (amount <= 0 || state.diamonds < amount) return@synchronized false
        persist(state.copy(diamonds = state.diamonds - amount))
        true
    }

    data class RewardInfo(
        val diamonds: Long, val canWatch: Boolean, val cooldownMsRemaining: Long,
        val todayCount: Int, val maxPerDay: Int, val nextAmount: Int, val integrityOk: Boolean
    )

    fun rewardInfo(): RewardInfo = synchronized(lock) {
        rolloverIfNeeded()
        val cd = cooldownRemaining().coerceAtLeast(0)
        val canWatch = integrityOk && cd <= 0 && state.dailyCount < 10
        val next = if (state.dailyCount == 9) 25 else 5
        RewardInfo(state.diamonds, canWatch, cd, state.dailyCount, 10, next, integrityOk)
    }

    // Token sekali-pakai per siklus tonton-iklan (dari RewardAdManager) supaya satu callback
    // reward yang sama tidak pernah diproses dua kali (mis. show() terpanggil dobel).
    private val consumedTokens = HashSet<String>()

    fun grantReward(token: String): Boolean = synchronized(lock) {
        if (!integrityOk) return@synchronized false
        if (token in consumedTokens) return@synchronized false
        rolloverIfNeeded()
        if (cooldownRemaining() > 0) return@synchronized false
        if (state.dailyCount >= 10) return@synchronized false
        val amount = if (state.dailyCount == 9) 25 else 5
        val nowElapsed = SystemClock.elapsedRealtime()
        val nowWall = System.currentTimeMillis()
        val cooldownMs = 30 * 60 * 1000L
        persist(
            state.copy(
                diamonds = state.diamonds + amount,
                dailyCount = state.dailyCount + 1,
                cooldownEndElapsed = nowElapsed + cooldownMs,
                anchorElapsed = nowElapsed,
                cooldownEndWallClock = nowWall + cooldownMs,
                anchorWallClock = nowWall
            )
        )
        consumedTokens.add(token)
        if (consumedTokens.size > 64) consumedTokens.clear()
        true
    }

    /** Dipanggil sekali saja saat file ledger belum ada, supaya saldo lama (sistem SharedPreferences) tidak hilang. */
    fun migrateFromLegacyIfEmpty(legacyDiamonds: Long) = synchronized(lock) {
        if (!file.exists()) persist(state.copy(diamonds = legacyDiamonds))
    }
}
