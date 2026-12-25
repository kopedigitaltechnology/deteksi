package dideteksi.app

import android.graphics.*
import android.media.*
import android.net.Uri
import android.webkit.JavascriptInterface
import androidx.exifinterface.media.ExifInterface
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import kotlin.concurrent.thread

class Bridge(private val a: MainActivity) {
    @Volatile var uri: Uri? = null
    @Volatile var out: File? = null
    @Volatile private var mime = ""
    @Volatile private var busy = false
    private val prefs = a.getSharedPreferences("credit", 0)

    init {
        // Migrasi satu kali: saldo lama (SharedPreferences polos, tidak terlindungi) dipindah
        // ke DiamondLedger yang tahan-rusak, supaya pengguna lama tidak kehilangan Diamond.
        // Kalau file ledger sudah ada (bukan instalasi/update pertama), ini tidak melakukan apa-apa.
        a.ledger.migrateFromLegacyIfEmpty(prefs.getInt("diamonds", 10).toLong())
    }

    @JavascriptInterface fun balance(): Int = a.ledger.diamonds().toInt()

    @JavascriptInterface fun rewardState(): String {
        val r = a.ledger.rewardInfo()
        return JSONObject()
            .put("diamonds", r.diamonds)
            .put("canWatch", r.canWatch)
            .put("cooldownMs", r.cooldownMsRemaining)
            .put("todayCount", r.todayCount)
            .put("maxPerDay", r.maxPerDay)
            .put("nextAmount", r.nextAmount)
            .put("integrityOk", r.integrityOk)
            .toString()
    }

    @JavascriptInterface fun watchAd() = a.runOnUiThread { a.watchAd() }

    private fun type(u: Uri) = a.contentResolver.getType(u) ?: ""
    private fun open(u: Uri) = a.contentResolver.openInputStream(u)!!
    private fun <T> retriever(u: Uri, f: (MediaMetadataRetriever) -> T): T {
        val r = MediaMetadataRetriever()
        return try { r.setDataSource(a, u); f(r) } finally { r.release() }
    }

    @JavascriptInterface fun cost(): Int {
        val u = uri ?: return 0
        return runCatching {
            if (type(u).startsWith("video/")) {
                val ms = retriever(u) { it.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong() }
                if (ms <= 10000) 3 else if (ms <= 20000) 5 else if (ms <= 60000) 7 else 20
            } else {
                val n = a.contentResolver.openFileDescriptor(u, "r")!!.use { it.statSize }
                if (n <= 1048576) 1 else if (n <= 5242880) 2 else 3
            }
        }.getOrDefault(0)
    }

    private fun job(op: String, work: (Uri, JSONObject) -> Unit) {
        val u = uri ?: return
        if (busy) return
        busy = true
        thread {
            val j = JSONObject().put("op", op)
            try { work(u, j); j.put("ok", true) }
            catch (e: Throwable) { j.put("ok", false).put("error", e.message ?: e.javaClass.simpleName) }
            busy = false
            a.send(j)
        }
    }

    @JavascriptInterface fun analyze() = job("analyze") { u, j -> scan(u, type(u).startsWith("image/"), j) }

    private fun scan(u: Uri, image: Boolean, j: JSONObject) {
        val meta = JSONObject()
        val extra = StringBuilder()
        val info = JSONObject()
        if (image) {
            val exif = open(u).use { ExifInterface(it) }
            ExifInterface::class.java.fields
                .filter { it.name.startsWith("TAG_") && it.type == String::class.java }
                .forEach { field ->
                    val tag = field.get(null) as String
                    val v = exif.getAttribute(tag)
                    if (v != null && v != "0" && tag != ExifInterface.TAG_XMP) {
                        (if (tag in listOf("ImageWidth", "ImageLength", "Orientation")) info else meta).put(tag, v.take(80))
                        extra.append(v).append(10.toChar())
                    }
                }
        } else retriever(u) { r ->
            listOf("Durasi (ms)" to 9, "Lebar" to 18, "Tinggi" to 19, "Rotasi" to 24, "Tanggal" to 5,
                "Lokasi" to 23, "Bitrate" to 20, "Audio" to 16)
                .forEach { (k, id) -> r.extractMetadata(id)?.let { (if (id == 5 || id == 23) meta else info).put(k, it) } }
        }
        val names = a.assets.open("ai_signatures.txt").bufferedReader().use { it.readLines() }
            .map { it.trim() }.filter { it.isNotEmpty() }.associate { "AI: $it" to it }
        val marks = names + mapOf(
            "Content Credentials (C2PA)" to "c2pa.", "XMP" to "<x:xmpmeta", "IPTC" to "Photoshop 3.0",
            "AI: IPTC trainedAlgorithmicMedia" to "trainedAlgorithmicMedia",
            "AI: IPTC composite AI" to "compositeWithTrainedAlgorithmicMedia",
            "AI: label AIGC Tiongkok (TC260)" to "tc260.org.cn/ns/AIGC",
            "AI: label AIGC (ContentProducer)" to "ContentProducer",
            "AI: parameter generator" to "Sampler: ")
        val found = LinkedHashSet<String>()
        open(u).use { s ->
            val buf = ByteArray(1 shl 20)
            var tail = ""
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                val text = tail + String(buf, 0, n, Charsets.ISO_8859_1)
                marks.forEach { (name, key) -> if (text.contains(key)) found.add(name) }
                tail = text.takeLast(64)
            }
        }
        marks.forEach { (name, key) -> if (extra.contains(key)) found.add(name) }
        j.put("info", info).put("meta", meta).put("marks", JSONArray(found.toList()))
    }

    @JavascriptInterface fun render() = job("render") { u, j ->
        val t = type(u)
        val image = t.startsWith("image/")
        var f = out
        if (f == null || !f.exists()) {
            val c = cost()
            check(c > 0) { "File tidak bisa dibaca" }
            check(a.ledger.diamonds() >= c) { "Diamond tidak cukup" }
            val ext = if (t == "image/png") "png" else if (t == "image/webp") "webp" else if (image) "jpg"
                else if (t == "video/webm") "webm" else "mp4"
            val n = File(a.cacheDir, "bersih.$ext")
            if (image) image(u, n, ext) else video(u, n, ext == "webm")
            mime = if (ext == "jpg") "image/jpeg" else if (image) "image/$ext" else "video/$ext"
            // Potongan sesungguhnya (atomik, tervalidasi ulang) baru di sini, setelah render berhasil.
            check(a.ledger.spend(c.toLong())) { "Diamond tidak cukup" }
            out = n
            f = n
        }
        scan(Uri.fromFile(f!!), image, j)
        j.getJSONObject("meta").remove("Tanggal")
        j.put("sha", sha(f!!))
    }

    private fun sha(f: File): String {
        val d = java.security.MessageDigest.getInstance("SHA-256")
        f.inputStream().use { s ->
            val b = ByteArray(65536)
            while (true) {
                val n = s.read(b)
                if (n < 0) break
                d.update(b, 0, n)
            }
        }
        return d.digest().joinToString("") { "%02x".format(it) }
    }

    @JavascriptInterface fun export() {
        val f = out ?: return
        a.runOnUiThread { a.save(f.name, mime) }
    }

    private fun image(u: Uri, f: File, ext: String) {
        val exif = open(u).use { ExifInterface(it) }
        val o = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)
        // Utamakan tanpa kompresi ulang (inti C++ teruji); format lain atau file tidak wajar dirender ulang.
        val clean = runCatching { NativeCore.stripImage(open(u).use { it.readBytes() }) }.getOrNull()
        if (clean != null) { f.writeBytes(clean); return }
        var b = open(u).use { BitmapFactory.decodeStream(it) } ?: error("Gambar rusak")
        val m = Matrix()
        if (exif.isFlipped) m.postScale(-1f, 1f)
        m.postRotate(exif.rotationDegrees.toFloat())
        if (!m.isIdentity) b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        val format = if (ext == "png") Bitmap.CompressFormat.PNG
            else if (ext == "webp") Bitmap.CompressFormat.WEBP else Bitmap.CompressFormat.JPEG
        f.outputStream().use { check(b.compress(format, 95, it)) { "Gagal merender" } }
    }

    // Salin ulang track video/audio tanpa encode ulang: kualitas tetap, metadata wadah dibuang.
    private fun video(u: Uri, f: File, webm: Boolean) {
        val ex = MediaExtractor()
        ex.setDataSource(a, u, null)
        val mux = MediaMuxer(f.path, if (webm) 1 else 0)
        try {
            val map = HashMap<Int, Int>()
            for (i in 0 until ex.trackCount) {
                val format = ex.getTrackFormat(i)
                val m = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!m.startsWith("video/") && !m.startsWith("audio/")) continue
                map[i] = mux.addTrack(format)
                ex.selectTrack(i)
            }
            if (!webm) retriever(u) { it.extractMetadata(24)?.toInt() }?.let { mux.setOrientationHint(it) }
            mux.start()
            val buf = ByteBuffer.allocate(8 shl 20)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val n = ex.readSampleData(buf, 0)
                if (n < 0) break
                val key = if (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0
                info.set(0, n, ex.sampleTime, key)
                mux.writeSampleData(map.getValue(ex.sampleTrackIndex), buf, info)
                ex.advance()
            }
            mux.stop()
        } finally {
            mux.release()
            ex.release()
        }
    }
}
