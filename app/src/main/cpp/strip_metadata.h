// Pembersih metadata foto (JPG/PNG/WEBP) — portabel C++17, tanpa dependensi.
// Piksel tidak disentuh. Dipakai bersama oleh Android/Windows/macOS/iOS lewat satu kode sumber.
#pragma once
#include <cstdint>
#include <cstring>
#include <vector>
#include <stdexcept>
namespace core {
using Bytes = std::vector<uint8_t>;

inline uint16_t be16(const uint8_t* p) { return (p[0]<<8)|p[1]; }
inline uint32_t be32(const uint8_t* p) { return (be16(p)<<16)|be16(p+2); }
inline uint32_t le32(const uint8_t* p) { return p[0]|(p[1]<<8)|(p[2]<<16)|((uint32_t)p[3]<<24); }

inline int jpegOrientation(const uint8_t* exifSeg, size_t n) {
    if (n < 10) return 1;
    try {
        const uint8_t* tiff = exifSeg + 10;
        bool little = tiff[0] == 0x49;
        auto r16 = [&](const uint8_t* p){ return little ? (p[0]|(p[1]<<8)) : be16(p); };
        auto r32 = [&](const uint8_t* p){ return little ? (p[0]|(p[1]<<8)|(p[2]<<16)|((uint32_t)p[3]<<24)) : be32(p); };
        uint32_t off = r32(tiff + 4);
        if (off + 2 > n - 10) return 1;
        int count = r16(tiff + off);
        for (int i = 0; i < count; i++) {
            const uint8_t* e = tiff + off + 2 + i*12;
            if (e + 10 > exifSeg + n) break;
            if (r16(e) == 0x112) return r16(e + 8);
        }
    } catch (...) {}
    return 1;
}

// Mengembalikan file JPG bersih. found diisi nama bagian yang dibuang.
inline Bytes stripJpeg(const Bytes& b, std::vector<std::string>& found) {
    if (b.size() < 4 || b[0] != 0xFF || b[1] != 0xD8) throw std::runtime_error("bukan JPEG");
    Bytes out;
    out.insert(out.end(), b.begin(), b.begin() + 2);
    size_t i = 2;
    int orientation = 1;
    bool gotOrientation = false;
    while (i + 4 <= b.size()) {
        if (b[i] != 0xFF) throw std::runtime_error("JPEG rusak");
        uint8_t m = b[i+1];
        if (m == 0xFF) { i++; continue; }
        if (m == 0xDA) break;
        size_t segLen = 2 + be16(&b[i+2]);
        if (i + segLen > b.size()) throw std::runtime_error("JPEG rusak");
        bool isIcc = (m == 0xE2 && segLen >= 15 && std::memcmp(&b[i+4], "ICC_PROFILE", 11) == 0);
        bool drop = (m == 0xFE) || (m >= 0xE1 && m <= 0xED && !isIcc) || (m == 0xEF);
        if (m == 0xE1 && segLen >= 8 && std::memcmp(&b[i+4], "Exif", 4) == 0) {
            orientation = jpegOrientation(&b[i], segLen);
            gotOrientation = true;
            found.push_back("EXIF");
        } else if (m == 0xE1) found.push_back("XMP");
        else if (m == 0xEB) found.push_back("C2PA");
        else if (m == 0xED) found.push_back("IPTC");
        else if (m == 0xFE) found.push_back("Komentar");
        else if (drop) found.push_back("Data tambahan");
        if (!drop) out.insert(out.end(), b.begin() + i, b.begin() + i + segLen);
        i += segLen;
    }
    if (gotOrientation && orientation > 1 && orientation < 9) {
        uint8_t exifMin[] = {0xFF,0xE1,0,34,'E','x','i','f',0,0,'M','M',0,42,0,0,0,8,
            0,1,1,18,0,3,0,0,0,1,0,(uint8_t)orientation,0,0,0,0,0,0};
        out.insert(out.begin() + 2, exifMin, exifMin + sizeof(exifMin));
    }
    size_t j = i;
    while (j + 1 < b.size()) {
        if (b[j] == 0xFF) {
            uint8_t m = b[j+1];
            if (m == 0xD9) break;
            if (m != 0 && m != 0xFF && !(m >= 0xD0 && m <= 0xD7)) { j += 2 + be16(&b[j+2]); continue; }
        }
        j++;
    }
    if (j + 1 >= b.size()) throw std::runtime_error("penanda akhir JPEG tidak ditemukan");
    out.insert(out.end(), b.begin() + i, b.begin() + j + 2);
    if (j + 2 < b.size()) found.push_back("Data tambahan");
    return out;
}

inline Bytes stripPng(const Bytes& b, std::vector<std::string>& found) {
    static const std::vector<std::pair<const char*,const char*>> names = {
        {"caBX","C2PA"},{"eXIf","EXIF"},{"tEXt","Teks"},{"zTXt","Teks"},{"iTXt","Teks/XMP"},{"tIME","Waktu"}};
    if (b.size() < 8 || std::memcmp(&b[1], "PNG", 3) != 0) throw std::runtime_error("bukan PNG");
    Bytes out(b.begin(), b.begin() + 8);
    size_t i = 8;
    while (i + 12 <= b.size()) {
        std::string type((const char*)&b[i+4], 4);
        size_t len = 12 + be32(&b[i]);
        if (i + len > b.size()) throw std::runtime_error("PNG rusak");
        bool drop = false;
        for (auto& n : names) if (type == n.first) { found.push_back(n.second); drop = true; break; }
        if (!drop) out.insert(out.end(), b.begin() + i, b.begin() + i + len);
        i += len;
        if (type == "IEND") break;
    }
    return out;
}

inline Bytes stripWebp(const Bytes& b, std::vector<std::string>& found) {
    if (b.size() < 12 || std::memcmp(&b[8], "WEBP", 4) != 0) throw std::runtime_error("bukan WEBP");
    Bytes out(b.begin(), b.begin() + 12);
    size_t i = 12;
    while (i + 8 <= b.size()) {
        std::string type((const char*)&b[i], 4);
        uint32_t n = le32(&b[i+4]);
        size_t len = 8 + n + (n & 1);
        if (i + len > b.size()) throw std::runtime_error("WEBP rusak");
        if (type == "EXIF") found.push_back("EXIF");
        else if (type == "XMP ") found.push_back("XMP");
        else if (type == "C2PA") found.push_back("C2PA");
        else {
            Bytes chunk(b.begin() + i, b.begin() + i + len);
            if (type == "VP8X" && chunk.size() > 8) chunk[8] &= ~0x0C;
            out.insert(out.end(), chunk.begin(), chunk.end());
        }
        i += len;
    }
    uint32_t size = (uint32_t)out.size() - 8;
    for (int k = 0; k < 4; k++) out[4+k] = (uint8_t)(size >> (8*k));
    return out;
}

// Mengenali format lalu membersihkan. Melempar runtime_error kalau format tidak dikenali.
inline Bytes stripImage(const Bytes& b, std::vector<std::string>& found) {
    if (b.size() > 3 && b[0] == 0xFF && b[1] == 0xD8) return stripJpeg(b, found);
    if (b.size() > 11 && std::memcmp(&b[1], "PNG", 3) == 0) return stripPng(b, found);
    if (b.size() > 11 && std::memcmp(&b[8], "WEBP", 4) == 0) return stripWebp(b, found);
    throw std::runtime_error("format tidak dikenali");
}
}
