// Buku-catatan diamond/hadiah yang tahan-rusak (tamper-evident).
// Catatan: ini INTEGRITAS (mendeteksi perubahan), bukan kerahasiaan.
// Kunci HMAC-nya WAJIB disimpan di tempat aman platform:
//   Android -> Android Keystore, iOS/macOS -> Keychain, Windows -> DPAPI/CNG.
// Kode ini sama di 4 platform; penyimpanan kuncinya beda per platform (lihat catatan di bawah).
#pragma once
#include "sha256.h"
#include <cstring>
#include <stdexcept>
namespace core {

#pragma pack(push,1)
struct LedgerRecord {
    uint64_t diamonds;
    uint64_t sequence;     // naik tiap transaksi -> mencegah file lama "ditaruh balik" (replay)
    uint8_t  tag[32];      // HMAC-SHA256(key, diamonds || sequence)
};
#pragma pack(pop)

inline void signRecord(LedgerRecord& r, const uint8_t* key, size_t keyLen) {
    uint8_t msg[16];
    std::memcpy(msg, &r.diamonds, 8);
    std::memcpy(msg + 8, &r.sequence, 8);
    auto tag = hmacSha256(key, keyLen, msg, 16);
    std::memcpy(r.tag, tag.data(), 32);
}

enum class LedgerStatus { Valid, Tampered, Replayed };

// lastSeenSequence: sequence tertinggi yang pernah berhasil diverifikasi sebelumnya (disimpan di secure storage juga).
inline LedgerStatus verifyRecord(const LedgerRecord& r, const uint8_t* key, size_t keyLen, uint64_t lastSeenSequence) {
    uint8_t msg[16];
    std::memcpy(msg, &r.diamonds, 8);
    std::memcpy(msg + 8, &r.sequence, 8);
    auto expect = hmacSha256(key, keyLen, msg, 16);
    // perbandingan waktu-konstan supaya tidak bocor info lewat timing
    uint8_t diff = 0;
    for (int i = 0; i < 32; i++) diff |= expect[i] ^ r.tag[i];
    if (diff != 0) return LedgerStatus::Tampered;
    if (r.sequence < lastSeenSequence) return LedgerStatus::Replayed;
    return LedgerStatus::Valid;
}
}
