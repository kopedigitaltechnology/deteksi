package dideteksi.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.nio.ByteBuffer

/** Hasil pemindaian: properti dasar, metadata/asal-usul, dan daftar indikator asal-AI yang ditemukan. */
data class ScanResult(
    val info: LinkedHashMap<String, String>,
    val meta: LinkedHashMap<String, String>,
    val marks: List<String>
)

/**
 * Logika inti analisis & render, dipindah dari Bridge (WebView lama) ke sini sebagai
 * fungsi Kotlin murni, dipakai langsung oleh UI native (Compose) lewat AppState.
 */
object MediaOps {
    fun type(ctx: Context, u: Uri): String = ctx.contentResolver.getType(u) ?: ""
    private fun open(ctx: Context, u: Uri) = ctx.contentResolver.openInputStream(u)!!

    private fun <T> retriever(ctx: Context, u: Uri, f: (MediaMetadataRetriever) -> T): T {
        val r = MediaMetadataRetriever()
        return try { r.setDataSource(ctx, u); f(r) } finally { r.release() }
    }

    /** Pembacaan ukuran/durasi tetap di Kotlin (butuh ContentResolver/MediaMetadataRetriever),
     *  tapi tabel harga & keputusan akhirnya di native (lihat pricing.h) — jadi dipanggil ulang
     *  tepat sebelum potong Diamond, bukan dipercaya dari hasil analisis sebelumnya. */
    fun cost(ctx: Context, u: Uri): Int = runCatching {
        if (type(ctx, u).startsWith("video/")) {
            val ms = retriever(ctx, u) { it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() }
            NativeCore.metricB(ms)
        } else {
            val n = ctx.contentResolver.openFileDescriptor(u, "r")!!.use { it.statSize }
            NativeCore.metricA(n)
        }
    }.getOrDefault(0)

    /** Thumbnail video untuk pratinjau native (menghindari pemutar video tertanam yang rawan glitch). */
    fun videoThumbnail(ctx: Context, u: Uri): Bitmap? = runCatching {
        retriever(ctx, u) { it.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) }
    }.getOrNull()

    /** base..99 dipakai progres pemindaian berbasis byte; 100 ditutup oleh pemanggil setelah selesai. */
    fun scan(ctx: Context, u: Uri, image: Boolean, base: Int = 0, onProgress: (Int) -> Unit = {}): ScanResult {
        val meta = LinkedHashMap<String, String>()
        val info = LinkedHashMap<String, String>()
        val extra = StringBuilder()
        if (image) {
            val exif = open(ctx, u).use { ExifInterface(it) }
            ExifInterface::class.java.fields
                .filter { it.name.startsWith("TAG_") && it.type == String::class.java }
                .forEach { field ->
                    val tag = field.get(null) as String
                    val v = exif.getAttribute(tag)
                    if (v != null && v != "0" && tag != ExifInterface.TAG_XMP) {
                        (if (tag in listOf("ImageWidth", "ImageLength", "Orientation")) info else meta)[tag] = v.take(80)
                        extra.append(v).append('\n')
                    }
                }
        } else retriever(ctx, u) { r ->
            listOf("Durasi (ms)" to 9, "Lebar" to 18, "Tinggi" to 19, "Rotasi" to 24, "Tanggal" to 5,
                "Lokasi" to 23, "Bitrate" to 20, "Audio" to 16)
                .forEach { (k, id) -> r.extractMetadata(id)?.let { (if (id == 5 || id == 23) meta else info)[k] = it } }
        }
        val names = ctx.assets.open("ai_signatures.txt").bufferedReader().use { it.readLines() }
            .map { it.trim() }.filter { it.isNotEmpty() }.associate { "AI: $it" to it }
        val marks = names + Engines.extra
        val apps = listOf("Canva", "CapCut", "capcut", "Adobe Photoshop", "Lightroom", "Adobe Premiere", "PicsArt", "Picsart",
            "Snapseed", "InShot", "KineMaster", "Alight Motion", "GIMP", "Filmora", "Meitu", "Lavf").associate { "APP: $it" to it }
        val found = LinkedHashSet<String>()
        open(ctx, u).use { s ->
            val buf = ByteArray(1 shl 20)
            var tail = ""
            val total = ctx.contentResolver.openFileDescriptor(u, "r")?.use { it.statSize } ?: 0L
            var done = 0L
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                done += n
                if (total > 0) onProgress((base + done * (99 - base) / total).toInt().coerceAtMost(99))
                val text = tail + String(buf, 0, n, Charsets.ISO_8859_1)
                (marks + apps).forEach { (name, key) -> if (text.contains(key)) found.add(name) }
                tail = text.takeLast(64)
            }
        }
        (marks + apps).forEach { (name, key) -> if (extra.contains(key)) found.add(name) }
        return ScanResult(info, meta, found.toList())
    }

    fun sha256(f: File): String {
        val d = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { s ->
            val b = ByteArray(65536)
            while (true) { val n = s.read(b); if (n < 0) break; d.update(b, 0, n) }
        }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    fun mimeFor(ext: String, image: Boolean) = if (ext == "jpg") "image/jpeg" else if (image) "image/$ext" else "video/$ext"

    fun extFor(t: String, image: Boolean) = if (t == "image/png") "png" else if (t == "image/webp") "webp" else if (image) "jpg"
        else if (t == "video/webm") "webm" else "mp4"

    fun renderImage(ctx: Context, u: Uri, f: File, ext: String) {
        val exif = open(ctx, u).use { ExifInterface(it) }
        // Utamakan tanpa kompresi ulang (inti C++ teruji); format lain atau file tidak wajar dirender ulang.
        val clean = runCatching { NativeCore.stripImage(open(ctx, u).use { it.readBytes() }) }.getOrNull()
        if (clean != null) { f.writeBytes(clean); return }
        var b = open(ctx, u).use { BitmapFactory.decodeStream(it) } ?: error("Gambar rusak")
        val m = Matrix()
        if (exif.isFlipped) m.postScale(-1f, 1f)
        m.postRotate(exif.rotationDegrees.toFloat())
        if (!m.isIdentity) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        val format = if (ext == "png") Bitmap.CompressFormat.PNG
            else if (ext == "webp") Bitmap.CompressFormat.WEBP else Bitmap.CompressFormat.JPEG
        f.outputStream().use { check(b.compress(format, 95, it)) { "Gagal merender" } }
    }

    // Salin ulang track video/audio tanpa encode ulang PIKSEL: kualitas gambar/suara dan
    // watermark apa pun di dalamnya (termasuk SynthID) tidak tersentuh, metadata wadah dibuang.
    // Satu hal YANG DIUBAH dengan sengaja: jam tayang (timestamp) tiap frame video ditulis
    // ulang jadi berjarak rata (constant frame rate), supaya "interval antar-frame tidak
    // stabil" yang terdeteksi Temporal Analysis benar-benar ikut diperbaiki -- bukan cuma
    // metadata EXIF/XMP yang dihapus. Jalur audio TIDAK ikut digeser waktunya.
    fun renderVideo(ctx: Context, u: Uri, f: File, webm: Boolean, onProgress: (Int) -> Unit) {
        val ex = MediaExtractor()
        ex.setDataSource(ctx, u, null)
        val mux = MediaMuxer(f.path, if (webm) 1 else 0)
        try {
            val map = HashMap<Int, Int>()
            var videoTrackIdx = -1
            for (i in 0 until ex.trackCount) {
                val format = ex.getTrackFormat(i)
                val m = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!m.startsWith("video/") && !m.startsWith("audio/")) continue
                map[i] = mux.addTrack(format)
                if (m.startsWith("video/")) videoTrackIdx = i
                ex.selectTrack(i)
            }
            // Pindai dulu (tanpa baca isi byte, cuma jam tayang) berapa rata-rata jarak antar
            // frame video SEHARUSNYA -- dipakai untuk menulis ulang jam tayang yang rata di
            // bawah, bukan untuk ditampilkan. Dibatasi 20.000 sampel supaya video sangat
            // panjang tetap cepat dipindai.
            var avgIntervalUs = 0L
            if (videoTrackIdx >= 0) runCatching {
                val pre = MediaExtractor()
                pre.setDataSource(ctx, u, null)
                pre.selectTrack(videoTrackIdx)
                var first = -1L; var last = -1L; var count = 0
                while (count < 20_000) {
                    val t = pre.sampleTime
                    if (t < 0) break
                    if (first < 0) first = t
                    last = t; count++
                    if (!pre.advance()) break
                }
                pre.release()
                if (count >= 2 && last > first) avgIntervalUs = (last - first) / (count - 1)
            }
            if (!webm) retriever(ctx, u) { it.extractMetadata(24)?.toInt() }?.let { mux.setOrientationHint(it) }
            mux.start()
            val dur = retriever(ctx, u) { it.extractMetadata(9)?.toLong() ?: 0L } * 1000
            val buf = ByteBuffer.allocate(8 shl 20)
            val info = MediaCodec.BufferInfo()
            var videoFrameIdx = 0L
            while (true) {
                val n = ex.readSampleData(buf, 0)
                if (n < 0) break
                val key = if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                val isVideo = ex.sampleTrackIndex == videoTrackIdx
                val pts = if (isVideo && avgIntervalUs > 0) (videoFrameIdx * avgIntervalUs).also { videoFrameIdx++ } else ex.sampleTime
                info.set(0, n, pts, key)
                mux.writeSampleData(map.getValue(ex.sampleTrackIndex), buf, info)
                if (dur > 0) onProgress((ex.sampleTime * 70 / dur).toInt().coerceIn(0, 70))
                ex.advance()
            }
            mux.stop()
        } finally {
            mux.release()
            ex.release()
        }
    }
}
