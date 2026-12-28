package dideteksi.app

// Pembungkus pemanggilan ke inti C++ (sudah lulus uji unit terpisah di luar Android).
object NativeCore {
    init { System.loadLibrary("dideteksi_core") }

    /** Hapus metadata JPG/PNG/WEBP. null = format tidak dikenali/rusak -> kode pemanggil pakai jalur render ulang. */
    external fun stripImage(input: ByteArray): ByteArray?

    // metricA/metricB = tabel harga Diamond (gambar/video), dikompilasi ke .so lewat pricing.h.
    // Nama dibuat generik dengan sengaja; lihat komentar di pricing.h.
    external fun metricA(bytes: Long): Int
    external fun metricB(ms: Long): Int

    // Catatan audit: signLedger/verifyLedger native (versi sebelumnya) sengaja DIHAPUS.
    // Android Keystore menolak mengekspor kunci mentah (itu intinya), jadi fungsi yang
    // butuh kunci mentah lewat JNI tidak akan pernah benar-benar jalan di Android. Logika
    // ledger yang sesungguhnya ada di DiamondLedger.kt + KeystoreKey.kt (lihat file itu).
    // sha256.h/ledger.h di app/src/main/cpp tetap disimpan sebagai spesifikasi yang sudah
    // teruji, untuk dipakai ulang di platform lain yang sistem kuncinya berbeda.
}
