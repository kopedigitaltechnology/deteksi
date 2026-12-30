package dideteksi.app

/**
 * Pengelompokan tanda-tangan metadata ke dalam "mesin" yang diminta pengguna:
 * AI Detection Models, Image Recognition, Video Recognition, Audio Recognition,
 * Content Moderation AI, Deepfake Detection, Provenance Detection.
 *
 * PENTING, jujur ke diri sendiri: ini BUKAN model AI yang benar-benar menganalisis
 * piksel/gelombang suara. Mekanismenya tetap sama seperti sebelumnya — mencari
 * potongan teks (nama software, field C2PA, dsb.) di dalam byte file — cuma kini
 * dikelompokkan di bawah nama mesin yang relevan, dan daftarnya diperluas supaya
 * lebih banyak jejak nyata yang tertangkap ("metadata" yang sudah ada TIDAK diubah
 * cara bacanya, cuma labelnya dikelompokkan + ditambah).
 *
 * "VeraDura" sengaja TIDAK diberi tanda-tangan: tidak ditemukan standar/produk
 * nyata dengan nama itu, jadi daripada mengarang pola yang tidak pernah match
 * (atau lebih buruk, salah match), kategori ini dibiarkan kosong dulu. Kasih tahu
 * aku nama field/perusahaan aslinya kalau ada, baru aku isi.
 */
object Engines {
    const val HASH = "Hash-Based Media Verification"
    const val PHASH = "Perceptual Hashing / Digital Fingerprinting"
    const val ELA = "Compression Artifact Analysis"
    const val PHASH_DCT = "pHash (DCT, gaya JImageHash)"
    const val VIDEO_CONTENT = "Video Content Analysis"
    const val TEMPORAL = "Temporal Analysis"
    const val MOTION = "Motion Photo / Live Photo"

    /** Mesin yang selalu dihitung dari isi file (bukan metadata) -- tidak pernah "hilang" meski metadata dihapus. */
    val ALWAYS_ON = setOf(HASH, PHASH, ELA, MOTION, PHASH_DCT, VIDEO_CONTENT, TEMPORAL)
    const val CAT_SYNTHID = "SynthID"
    const val CAT_PROVENANCE = "Provenance Detection"
    const val CAT_IMAGE = "Image Recognition"
    const val CAT_VIDEO = "Video Recognition"
    const val CAT_AUDIO = "Audio Recognition"
    const val CAT_DEEPFAKE = "Deepfake Detection"
    const val CAT_MODERATION = "Content Moderation AI"
    const val CAT_GENERAL = "AI Detection Models"

    /** Urutan tampil di layar, dari yang paling kuat buktinya ke yang paling umum. */
    val order = listOf(CAT_SYNTHID, CAT_PROVENANCE, CAT_IMAGE, CAT_VIDEO, CAT_AUDIO, CAT_DEEPFAKE, CAT_MODERATION, CAT_GENERAL)

    // Kategori untuk tiap baris asli di assets/ai_signatures.txt (tanpa prefiks "AI: ").
    // Baris yang tidak terdaftar di sini otomatis jatuh ke CAT_GENERAL (lihat categoryOf di bawah).
    private val rawCategory: Map<String, String> = mapOf(
        "gpt-image" to CAT_IMAGE, "DALL-E" to CAT_IMAGE, "sora-2" to CAT_VIDEO, "Seedance" to CAT_VIDEO,
        "Seedream" to CAT_IMAGE, "Jimeng" to CAT_VIDEO, "Google Generative AI" to CAT_PROVENANCE,
        "Made with Google AI" to CAT_PROVENANCE, "veo-3" to CAT_VIDEO, "Nano Banana" to CAT_IMAGE,
        "Midjourney" to CAT_IMAGE, "Stable Diffusion" to CAT_IMAGE, "ComfyUI" to CAT_IMAGE,
        "AUTOMATIC1111" to CAT_IMAGE, "InvokeAI" to CAT_IMAGE, "Fooocus" to CAT_IMAGE, "NovelAI" to CAT_IMAGE,
        "FLUX.1" to CAT_IMAGE, "Black Forest Labs" to CAT_IMAGE, "Adobe Firefly" to CAT_IMAGE,
        "Ideogram" to CAT_IMAGE, "Leonardo.Ai" to CAT_IMAGE, "Recraft" to CAT_IMAGE, "Playground AI" to CAT_IMAGE,
        "Krea.ai" to CAT_IMAGE, "RunwayML" to CAT_VIDEO, "Runway Gen" to CAT_VIDEO, "KlingAI" to CAT_VIDEO,
        "Kling AI" to CAT_VIDEO, "Hailuo" to CAT_VIDEO, "MiniMax" to CAT_VIDEO, "PixVerse" to CAT_VIDEO,
        "Pika Labs" to CAT_VIDEO, "Luma AI" to CAT_VIDEO, "Dream Machine" to CAT_VIDEO, "HunyuanVideo" to CAT_VIDEO,
        "Tongyi Wanxiang" to CAT_VIDEO, "wan2." to CAT_VIDEO, "HeyGen" to CAT_VIDEO, "Synthesia" to CAT_VIDEO,
        "ElevenLabs" to CAT_AUDIO, "suno.com" to CAT_AUDIO, "udio.com" to CAT_AUDIO,
        "Bing Image Creator" to CAT_IMAGE, "Microsoft Designer" to CAT_IMAGE, "Grok Imagine" to CAT_IMAGE,
        "SeaArt" to CAT_IMAGE, "Tensor.Art" to CAT_IMAGE, "Civitai" to CAT_IMAGE, "PixAI" to CAT_IMAGE,
        "NightCafe" to CAT_IMAGE, "Artbreeder" to CAT_IMAGE, "Craiyon" to CAT_IMAGE, "Higgsfield" to CAT_VIDEO
        // ChatGPT, GPT-4o, OpenAI, Dreamina, Doubao, Meta AI: sengaja tidak dipetakan -> CAT_GENERAL (lintas-media).
    )

    /** Tanda tangan TAMBAHAN di luar ai_signatures.txt, sudah berikut kategorinya masing-masing. */
    val extra: Map<String, String> = linkedMapOf(
        // Provenance Detection: field C2PA generik + label asal-konten resmi lain.
        "Content Credentials (C2PA)" to "c2pa.",
        "C2PA: claim_generator" to "claim_generator",
        "XMP" to "<x:xmpmeta", "IPTC" to "Photoshop 3.0",
        "AI: IPTC trainedAlgorithmicMedia" to "trainedAlgorithmicMedia",
        "AI: IPTC composite AI" to "compositeWithTrainedAlgorithmicMedia",
        "AI: label AIGC Tiongkok (TC260)" to "tc260.org.cn/ns/AIGC",
        "AI: label AIGC (ContentProducer)" to "ContentProducer",
        // Image Recognition: parameter generatif umum (keluarga Stable Diffusion) + watermark Google.
        "AI: parameter generator" to "Sampler: ",
        "SynthID (disebut di metadata)" to "SynthID",
        // Deepfake Detection: jejak aplikasi tukar-wajah/deepfake — terpisah dari daftar aplikasi edit biasa.
        "Reface" to "Reface", "FaceApp" to "FaceApp", "Wombo" to "WOMBO", "Deepswap" to "Deepswap",
        "Vidnoz" to "Vidnoz", "DeepFaceLab" to "DeepFaceLab",
        // Content Moderation AI: label moderasi otomatis umum (jarang muncul di galeri biasa,
        // tapi kadang tertinggal kalau file sempat lewat pipeline moderasi platform).
        "Google SafeSearch" to "SafeSearchAnnotation",
        "AWS Rekognition Moderation" to "ModerationLabel",
        "Hive Moderation" to "hive-moderation"
    )

    private val extraCategory: Map<String, String> = mapOf(
        "Content Credentials (C2PA)" to CAT_PROVENANCE, "C2PA: claim_generator" to CAT_PROVENANCE,
        "XMP" to CAT_PROVENANCE, "IPTC" to CAT_PROVENANCE,
        "AI: IPTC trainedAlgorithmicMedia" to CAT_PROVENANCE, "AI: IPTC composite AI" to CAT_PROVENANCE,
        "AI: label AIGC Tiongkok (TC260)" to CAT_PROVENANCE, "AI: label AIGC (ContentProducer)" to CAT_PROVENANCE,
        "AI: parameter generator" to CAT_IMAGE, "SynthID (disebut di metadata)" to CAT_SYNTHID,
        "Reface" to CAT_DEEPFAKE, "FaceApp" to CAT_DEEPFAKE, "Wombo" to CAT_DEEPFAKE, "Deepswap" to CAT_DEEPFAKE,
        "Vidnoz" to CAT_DEEPFAKE, "DeepFaceLab" to CAT_DEEPFAKE,
        "Google SafeSearch" to CAT_MODERATION, "AWS Rekognition Moderation" to CAT_MODERATION,
        "Hive Moderation" to CAT_MODERATION
    )

    /** label hasil pindai (persis seperti di ScanResult.marks, tanpa "APP: ") -> nama mesin. */
    val categoryOf: Map<String, String> = rawCategory.mapKeys { "AI: ${it.key}" } + extraCategory

    /** Pemeriksaan forensik yang bisa dijalankan langsung di HP, dari data yang benar-benar ada di file. */
    fun forensics(ctx: android.content.Context, u: android.net.Uri, image: Boolean, r: ScanResult): Map<String, String> {
        val out = linkedMapOf<String, String>()
        if (!image) out.putAll(videoForensics(ctx, u))
        val issues = mutableListOf<String>()
        val taken = r.meta["DateTimeOriginal"]
        val changed = r.meta["DateTime"]
        if (taken != null && changed != null && taken.take(16) != changed.take(16)) issues += "diubah setelah diambil ($changed)"
        val tomorrow = java.text.SimpleDateFormat("yyyy:MM:dd HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date(System.currentTimeMillis() + 86_400_000))
        if (taken != null && taken > tomorrow) issues += "tanggal pengambilan ada di masa depan"
        if (r.meta["Make"] != null && r.marks.any { it.startsWith("AI: ") }) issues += "tercatat dari kamera tetapi ada label AI"
        if (image) runCatching {
            val o = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(u)!!.use { android.graphics.BitmapFactory.decodeStream(it, null, o) }
            val w = r.meta["PixelXDimension"]?.toIntOrNull() ?: 0
            val h = r.meta["PixelYDimension"]?.toIntOrNull() ?: 0
            if (w > 0 && h > 0 && setOf(w, h) != setOf(o.outWidth, o.outHeight)) issues += "ukuran di metadata berbeda dari ukuran gambar"
        }
        if (issues.isNotEmpty()) out["Metadata Consistency Checking"] = issues.joinToString("; ")
        if (image) runCatching {
            val xmp = ctx.contentResolver.openInputStream(u)!!.use {
                androidx.exifinterface.media.ExifInterface(it).getAttribute(androidx.exifinterface.media.ExifInterface.TAG_XMP)
            }.orEmpty()
            val agents = Regex("softwareAgent(?:=\"|>)([^\"<]+)").findAll(xmp).map { it.groupValues[1] }.distinct().toList()
            if (agents.isNotEmpty()) out["Content History Analysis"] = agents.joinToString(" -> ")
        }
        runCatching {
            val md = java.security.MessageDigest.getInstance("SHA-256")
            ctx.contentResolver.openInputStream(u)!!.use { s ->
                val b = ByteArray(1 shl 16)
                while (true) { val n = s.read(b); if (n < 0) break; md.update(b, 0, n) }
            }
            out[HASH] = md.digest().joinToString("") { "%02x".format(it) }
        }
        // Sidik jari isi gambar (dHash 64-bit): dihitung dari PIKSEL, bukan metadata, jadi nilainya
        // TIDAK berubah walau metadata dihapus -- itu disengaja, bukan bug (lihat report() di bawah).
        val bmp: android.graphics.Bitmap? = if (image) runCatching {
            ctx.contentResolver.openInputStream(u)!!.use { android.graphics.BitmapFactory.decodeStream(it) }
        }.getOrNull() else runCatching {
            val mr = android.media.MediaMetadataRetriever()
            try { mr.setDataSource(ctx, u); mr.getFrameAtTime(0) } finally { mr.release() }
        }.getOrNull()
        bmp?.let {
            val suffix = if (!image) " (frame pertama)" else ""
            out[PHASH] = dHash(it) + suffix
            out[PHASH_DCT] = pHashDct(it) + suffix
        }
        // Motion Photo (Google) / Live Photo: format publik terdokumentasi -- bukan hasil AI,
        // cuma penanda "ini foto diam ATAU ada video pendek yang ikut tersimpan di baliknya".
        if (image) runCatching {
            val xmp = ctx.contentResolver.openInputStream(u)!!.use {
                androidx.exifinterface.media.ExifInterface(it).getAttribute(androidx.exifinterface.media.ExifInterface.TAG_XMP)
            }.orEmpty()
            val isMotion = Regex("MotionPhoto(?:>|=\"1\")|GCamera:MicroVideo=\"1\"").containsMatchIn(xmp)
            if (isMotion) out[MOTION] = "Ya, ada video pendek tertanam di balik foto ini"
        }
        // Error Level Analysis sederhana: tekan ulang sebagai JPEG kualitas tetap lalu bandingkan
        // selisihnya. Selisih tinggi di SEBAGIAN area (bukan rata) kerap menandakan bagian itu
        // ditempel/diedit belakangan -- teknik forensik klasik, bukan AI, dan bukan bukti pasti.
        if (image) bmp?.let { out[ELA] = errorLevel(it) }
        return out
    }

    /**
     * Fakta teknis video langsung dari kontainernya (codec, resolusi, jumlah jalur) lewat
     * MediaExtractor, TANPA decode gambar dan TANPA model AI -- bukan klasifikasi "asli/AI",
     * cuma data mentah yang memang ada di file. "Frame Classification" (mengklasifikasi tiap
     * frame asli/AI) TIDAK ada di sini -- itu butuh model terlatih yang tidak saya punya.
     */
    private fun videoForensics(ctx: android.content.Context, u: android.net.Uri): Map<String, String> {
        val out = linkedMapOf<String, String>()
        runCatching {
            val ex = android.media.MediaExtractor()
            ex.setDataSource(ctx, u, null)
            var videoTrack = -1
            var fmt: android.media.MediaFormat? = null
            var nVideo = 0; var nAudio = 0
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) { nVideo++; if (videoTrack < 0) { videoTrack = i; fmt = f } }
                if (mime.startsWith("audio/")) nAudio++
            }
            val f = fmt ?: run { ex.release(); return out }
            val codec = f.getString(android.media.MediaFormat.KEY_MIME) ?: "?"
            val w = if (f.containsKey(android.media.MediaFormat.KEY_WIDTH)) f.getInteger(android.media.MediaFormat.KEY_WIDTH) else 0
            val h = if (f.containsKey(android.media.MediaFormat.KEY_HEIGHT)) f.getInteger(android.media.MediaFormat.KEY_HEIGHT) else 0
            val declaredDurUs = if (f.containsKey(android.media.MediaFormat.KEY_DURATION)) f.getLong(android.media.MediaFormat.KEY_DURATION) else -1L
            out[VIDEO_CONTENT] = "Codec $codec, ${w}x$h, $nVideo jalur video, $nAudio jalur audio" +
                if (nVideo > 1) " (lebih dari 1 jalur video -- tidak lazim, bisa indikasi sisipan)" else ""

            ex.selectTrack(videoTrack)
            val times = mutableListOf<Long>()
            var n = 0
            while (n < 400) {
                val t = ex.sampleTime
                if (t < 0) break
                times.add(t)
                if (!ex.advance()) break
                n++
            }
            ex.release()
            if (times.size >= 3) {
                val diffs = times.zipWithNext { a, b -> b - a }.filter { it > 0 }
                if (diffs.isNotEmpty()) {
                    val mean = diffs.average()
                    val sd = kotlin.math.sqrt(diffs.sumOf { (it - mean) * (it - mean) } / diffs.size)
                    val cv = if (mean > 0) sd / mean else 0.0
                    val notes = mutableListOf(
                        if (cv > 0.25) "interval antar-frame tidak stabil (indikasi variable frame rate/re-encode)"
                        else "interval antar-frame stabil"
                    )
                    val last = times.max()
                    if (declaredDurUs > 0 && kotlin.math.abs(declaredDurUs - last) > declaredDurUs * 0.15)
                        notes += "durasi di metadata tidak cocok dengan durasi sampel yang terbaca"
                    out[TEMPORAL] = notes.joinToString("; ") + if (n >= 400) " (dari ${times.size} sampel pertama)" else ""
                }
            }
        }
        return out
    }

    /**
     * pHash gaya JImageHash (algoritma Dr. Neal Krawetz, dasar dari kelas PerceptiveHash di
     * library tersebut): grayscale -> perkecil ke 32x32 -> DCT 2D -> ambil blok 8x8
     * frekuensi-rendah -> tiap bit = apakah nilainya di atas median blok itu.
     *
     * CATATAN JUJUR: library JImageHash aslinya TIDAK bisa dipasang langsung di Android --
     * API intinya (hash(BufferedImage), ImageIO.read(File)) memakai java.awt.image dan
     * javax.imageio milik Java desktop, yang tidak ada di runtime Android (akan gagal
     * compile/crash, bukan sekadar lambat). Jadi ini bukan memanggil library mereka, tapi
     * menulis ulang algoritmanya sendiri (dipublikasikan, MIT-licensed) langsung di atas
     * android.graphics.Bitmap, supaya hasilnya sungguh jalan di HP -- bukan sekadar nama.
     * Lebih tahan terhadap kompresi/resize dibanding dHash biasa (lihat field terpisah di atas).
     */
    private fun pHashDct(src: android.graphics.Bitmap): String {
        val n = 32
        val g = android.graphics.Bitmap.createScaledBitmap(src, n, n, true)
        val mat = Array(n) { y -> DoubleArray(n) { x -> android.graphics.Color.luminance(g.getPixel(x, y)).toDouble() } }
        fun dct1D(vec: DoubleArray): DoubleArray {
            val out = DoubleArray(n)
            for (k in 0 until n) {
                var sum = 0.0
                for (i in 0 until n) sum += vec[i] * kotlin.math.cos(Math.PI / n * (i + 0.5) * k)
                out[k] = sum * if (k == 0) kotlin.math.sqrt(1.0 / n) else kotlin.math.sqrt(2.0 / n)
            }
            return out
        }
        val rows = Array(n) { y -> dct1D(mat[y]) }
        val freq = Array(n) { ky -> dct1D(DoubleArray(n) { x -> rows[x][ky] }) }
        // freq[kx][ky]; ambil blok 8x8 frekuensi rendah (lompati DC [0][0] saat hitung median saja)
        val block = DoubleArray(64) { i -> freq[i / 8][i % 8] }
        val median = block.filterIndexed { i, _ -> i != 0 }.sorted().let { it[it.size / 2] }
        val bits = block.joinToString("") { if (it > median) "1" else "0" }
        return (0 until 16).joinToString("") { i -> bits.substring(i * 4, i * 4 + 4).toInt(2).toString(16) }
    }

    private fun dHash(src: android.graphics.Bitmap): String {
        val g = android.graphics.Bitmap.createScaledBitmap(src, 9, 8, true)
        val bits = StringBuilder()
        for (y in 0 until 8) for (x in 0 until 8) {
            val l = android.graphics.Color.luminance(g.getPixel(x, y))
            val r = android.graphics.Color.luminance(g.getPixel(x + 1, y))
            bits.append(if (l > r) '1' else '0')
        }
        return (0 until 16).joinToString("") { i -> bits.substring(i * 4, i * 4 + 4).toInt(2).toString(16) }
    }

    private fun errorLevel(src: android.graphics.Bitmap): String {
        val out = java.io.ByteArrayOutputStream()
        src.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
        val re = android.graphics.BitmapFactory.decodeByteArray(out.toByteArray(), 0, out.size())
        val w = minOf(src.width, re.width); val h = minOf(src.height, re.height)
        if (w < 16 || h < 16) return "Gambar terlalu kecil untuk dianalisis"
        val gx = 12; val gy = 12
        val cellDiffs = DoubleArray(gx * gy)
        for (cy in 0 until gy) for (cx in 0 until gx) {
            var sum = 0L; var n = 0
            val x0 = cx * w / gx; val x1 = (cx + 1) * w / gx
            val y0 = cy * h / gy; val y1 = (cy + 1) * h / gy
            var y = y0
            while (y < y1) {
                var x = x0
                while (x < x1) {
                    val a = src.getPixel(x, y); val b = re.getPixel(x, y)
                    sum += kotlin.math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) +
                        kotlin.math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) +
                        kotlin.math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b))
                    n += 3; x += 4
                }
                y += 4
            }
            cellDiffs[cy * gx + cx] = if (n > 0) sum.toDouble() / n else 0.0
        }
        val mean = cellDiffs.average()
        val sd = kotlin.math.sqrt(cellDiffs.sumOf { (it - mean) * (it - mean) } / cellDiffs.size)
        val hot = cellDiffs.count { sd > 0.5 && it > mean + 2 * sd }
        return when {
            sd < 0.4 -> "Selisih kompresi merata (tidak ada area mencolok)"
            hot in 1..(gx * gy / 3) -> "Ada $hot area dengan selisih kompresi mencolok dibanding sekitarnya (indikasi, bukan kepastian)"
            else -> "Selisih kompresi bervariasi tapi menyebar luas (kurang meyakinkan sebagai indikasi edit lokal)"
        }
    }

    fun of(label: String): String = categoryOf[label] ?: CAT_GENERAL

    /** Bandingkan temuan sebelum dan sesudah dihapus: apa yang hilang, apa yang masih ada. */
    fun report(before: Map<String, String>, after: Map<String, String>): Map<String, String> {
        val out = linkedMapOf<String, String>()
        before.keys.filter { it != "Jenis media" && it !in ALWAYS_ON }.forEach { k ->
            out[k] = after[k]?.let { "Masih ada: $it" } ?: "Jejak metadata dihapus"
        }
        after.forEach { (k, v) -> if (k != "Jenis media" && k !in ALWAYS_ON && k !in out) out[k] = "Masih ada: $v" }
        if (CAT_SYNTHID in before) out[CAT_SYNTHID] =
            if (CAT_SYNTHID in after) "Dipertahankan" else "Watermark tidak disentuh (tulisan di metadata video ikut terhapus)"
        if (out.isNotEmpty()) out["Catatan"] = "Yang dihapus hanya metadata. Watermark SynthID, kalau ada, tetap dipertahankan."
        // Baris di bawah SENGAJA paling akhir: nilainya menimpa apa pun di atas, supaya field
        // "selalu-aktif" (hash, phash, ELA) menampilkan hasil pindai ULANG yang sebenarnya,
        // bukan ikut dianggap "masih ada".
        ALWAYS_ON.forEach { k -> after[k]?.let { out[k] = it } }
        if (MOTION in before) out[MOTION] = if (MOTION in after) "Video pendek di baliknya tetap ada (bukan jejak AI, tidak ikut dihapus)" else "Hilang"
        return out
    }
}
