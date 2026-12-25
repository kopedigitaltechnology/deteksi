package dideteksi.app

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac

// Kunci HMAC untuk buku-catatan Diamond disimpan di Android Keystore (bukan di dalam APK,
// bukan di SharedPreferences), jadi kunci mentahnya tidak pernah ada sebagai byte biasa —
// Keystore memang dirancang menolak mengekspornya. Satu-satunya cara memakainya adalah lewat
// javax.crypto.Mac seperti di bawah ini (bukan diteruskan ke kode native, yang tidak mungkin
// menerima kunci mentah dari Keystore sama sekali).
object KeystoreKey {
    private const val ALIAS = "dideteksi_ledger_key"

    private fun ensureKey() {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias(ALIAS)) return
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore")
        kg.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_SIGN).build())
        kg.generateKey()
    }

    fun hmac(data: ByteArray): ByteArray {
        ensureKey()
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = ks.getKey(ALIAS, null)
        return Mac.getInstance("HmacSHA256").apply { init(key) }.doFinal(data)
    }
}
