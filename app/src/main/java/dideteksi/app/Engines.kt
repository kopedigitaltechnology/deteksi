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

    fun of(label: String): String = categoryOf[label] ?: CAT_GENERAL

    /** Bandingkan temuan sebelum dan sesudah dihapus: apa yang hilang, apa yang masih ada. */
    fun report(before: Map<String, String>, after: Map<String, String>): Map<String, String> {
        val out = linkedMapOf<String, String>()
        before.keys.filter { it != "Jenis media" }.forEach { k ->
            out[k] = after[k]?.let { "Masih ada: $it" } ?: "Jejak metadata dihapus"
        }
        after.forEach { (k, v) -> if (k != "Jenis media" && k !in out) out[k] = "Masih ada: $v" }
        if (CAT_SYNTHID in before) out[CAT_SYNTHID] =
            if (CAT_SYNTHID in after) "Dipertahankan" else "Watermark tidak disentuh (tulisan di metadata video ikut terhapus)"
        if (out.isNotEmpty()) out["Catatan"] = "Yang dihapus hanya metadata. Watermark SynthID, kalau ada, tetap dipertahankan."
        return out
    }
}
