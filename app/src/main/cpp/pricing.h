#pragma once
#include <cstdint>

// Tabel harga Diamond. Sengaja dikompilasi ke .so (dipanggil lewat JNI), bukan
// ditulis sebagai angka polos di bytecode Kotlin/Smali — supaya menambal harga
// lewat decompile-APK-biasa (baca/edit smali, lalu re-sign) jauh lebih sulit:
// perlu menambal biner ARM/x86 yang sudah di-strip simbolnya (lihat CMakeLists:
// strip di release), bukan sekadar mengedit satu baris teks.
//
// CATATAN JUJUR: ini memperkeras jalur paling umum (decompile APK), BUKAN
// jalur root/Frida (hook saat runtime) — itu baru benar-benar tertutup kalau
// jumlah Diamond divalidasi di server (lihat opsi B yang sudah dibahas).
namespace core {

inline int priceForImage(uint64_t bytes) {
    if (bytes <= 1048576ULL) return 3;
    if (bytes <= 5242880ULL) return 6;
    return 3; // > 5 MB: sesuai aturan terbaru (lebih murah dari tier menengah)
}

inline int priceForVideo(uint64_t ms) {
    if (ms <= 10000ULL) return 5;
    if (ms <= 20000ULL) return 10;
    if (ms <= 30000ULL) return 20;
    if (ms <= 40000ULL) return 30;
    if (ms <= 60000ULL) return 50;
    if (ms <= 120000ULL) return 100;
    return 205;
}

} // namespace core
