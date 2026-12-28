// Jembatan JNI: Kotlin memanggil inti C++ yang sudah teruji (strip_metadata.h).
//
// Catatan audit: signLedger/verifyLedger native (versi sebelumnya) sudah DIHAPUS dari sini.
// Android Keystore menolak mengekspor kunci mentah (itu memang intinya, supaya kunci tidak
// bisa dicuri walau APK didekompilasi), jadi fungsi yang mengharuskan kunci mentah lewat JNI
// tidak akan pernah benar-benar terpakai di jalur produksi Android. Logika buku-catatan
// Diamond yang sesungguhnya kini di DiamondLedger.kt, HMAC-nya dihitung lewat KeystoreKey.kt
// (javax.crypto.Mac terikat ke Keystore). sha256.h/ledger.h tetap disimpan di folder ini,
// sudah teruji, sebagai acuan kalau nanti logika yang sama dipakai di platform lain.
#include <jni.h>
#include <vector>
#include <string>
#include "strip_metadata.h"
#include "pricing.h"

using namespace core;

extern "C" JNIEXPORT jbyteArray JNICALL
Java_dideteksi_app_NativeCore_stripImage(JNIEnv* env, jobject, jbyteArray input) {
    jsize n = env->GetArrayLength(input);
    Bytes in(n);
    env->GetByteArrayRegion(input, 0, n, (jbyte*)in.data());
    std::vector<std::string> found;
    try {
        Bytes out = stripImage(in, found);
        jbyteArray result = env->NewByteArray(out.size());
        env->SetByteArrayRegion(result, 0, out.size(), (jbyte*)out.data());
        return result;
    } catch (const std::exception&) {
        return nullptr; // Kotlin: null berarti jatuh ke render ulang (format tidak dikenali/rusak)
    }
}

// Diberi nama generik (bukan "price"/"cost") supaya tidak langsung kelihatan
// fungsinya apa cuma dari daftar simbol JNI di APK.
extern "C" JNIEXPORT jint JNICALL
Java_dideteksi_app_NativeCore_metricA(JNIEnv*, jobject, jlong bytes) {
    return core::priceForImage(static_cast<uint64_t>(bytes));
}

extern "C" JNIEXPORT jint JNICALL
Java_dideteksi_app_NativeCore_metricB(JNIEnv*, jobject, jlong ms) {
    return core::priceForVideo(static_cast<uint64_t>(ms));
}
