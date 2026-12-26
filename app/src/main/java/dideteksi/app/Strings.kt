package dideteksi.app

/** Teks dwibahasa (ID/EN) native — pengganti terjemahan yang dulu ada di index.html. */
data class Txt(val id: String, val en: String)
fun Txt.of(lang: Lang): String = if (lang == Lang.ID) id else en

object Str {
    val appName = Txt("AI DETECTION REMOVER", "AI DETECTION REMOVER")
    val mediaInputTitle = Txt("Input Media", "Media Input")
    val mediaInputSub = Txt("Pilih file untuk memulai analisis", "Choose a file to start analyzing")
    val dropTitle = Txt("Ketuk untuk memilih media", "Tap to choose media")
    val dropDesc = Txt(
        "Pilih foto atau video dari perangkat Anda. Analisis berjalan otomatis.",
        "Pick a photo or video from your device. Analysis runs automatically."
    )
    val pickBtn = Txt("PILIH FILE", "CHOOSE FILE")
    val pickOther = Txt("Pilih media lain", "Choose another")
    val scannerTitle = Txt("Pemindai Deteksi AI", "AI Detection Scanner")
    val scannerSub = Txt("Informasi asal media dan indikator keaslian", "Media origin info and authenticity signals")
    val waitingTitle = Txt("Menunggu media", "Waiting for media")
    val waitingDesc = Txt("Pilih gambar atau video untuk memulai.", "Choose an image or video to begin.")
    val analyzing = Txt("Menganalisis media…", "Analyzing media…")
    val rendering = Txt("Memproses media…", "Processing media…")
    val exporting = Txt("Mengekspor…", "Exporting…")
    val statusAnalyzed = Txt("Analisis selesai", "Analysis complete")
    val statusRendered = Txt("Metadata dihapus, siap diekspor", "Metadata removed, ready to export")
    val statusFailed = Txt("Gagal memproses", "Processing failed")
    val formatLabel = Txt("Format & properti", "Format & properties")
    val metaLabel = Txt("Metadata / asal-usul", "Metadata / provenance")
    val aiLabel = Txt("Indikator asal AI", "AI origin indicators")
    val hashLabel = Txt("SHA-256 file", "File SHA-256")
    val none = Txt("Tidak ditemukan", "None found")
    val notCalculated = Txt("Belum dihitung", "Not calculated yet")
    val btnProcess = Txt("HAPUS DETEKSI AI", "REMOVE AI DETECTION")
    val btnExport = Txt("EKSPOR", "EXPORT")
    val noteRender = Txt(
        "Render menghapus metadata, termasuk kredensial keaslian. Tidak menjamin lolos deteksi AI.",
        "Rendering strips metadata, including authenticity credentials. Not a guarantee against AI detection."
    )
    val insufficient = Txt("Diamond tidak cukup untuk proses ini.", "Not enough Diamonds for this.")
    val savedOk = Txt("Tersimpan", "Saved")
    val savedFail = Txt("Gagal menyimpan", "Save failed")
    val navHome = Txt("Beranda", "Home")
    val navGift = Txt("Hadiah", "Rewards")
    val navSettings = Txt("Pengaturan", "Settings")
    val settingsTitle = Txt("Pengaturan", "Settings")
    val langLabel = Txt("Bahasa", "Language")
    val langSub = Txt("Pilih bahasa aplikasi", "Choose app language")
    val themeLabel = Txt("Tampilan", "Appearance")
    val themeSub = Txt("Pilih tema aplikasi", "Choose app theme")
    val themeLight = Txt("Terang", "Light")
    val themeDark = Txt("Gelap", "Dark")
    val versionLabel = Txt("Versi aplikasi", "App version")
    val checkUpdateBtn = Txt("CEK PEMBARUAN", "CHECK UPDATES")
    val checking = Txt("Memeriksa…", "Checking…")
    val devLabel = Txt("Developer", "Developer")
    val devSub = Txt("Kope Digital Technology", "Kope Digital Technology")
    val websiteBtn = Txt("WEBSITE", "WEBSITE")
    val privacyLabel = Txt("Kebijakan Privasi", "Privacy Policy")
    val privacySub = Txt("Informasi penggunaan media dan privasi", "How media and privacy are handled")
    val viewBtn = Txt("LIHAT", "VIEW")
    val privacyTitle = Txt("Kebijakan Privasi", "Privacy Policy")
    val privacy1 = Txt("1. Pemrosesan media", "1. Media processing")
    val privacy1Desc = Txt(
        "Foto dan video diproses sepenuhnya di perangkat ini dan tidak dikirim ke server mana pun.",
        "Photos and videos are processed entirely on this device and never sent to any server."
    )
    val privacy2 = Txt("2. Kegunaan aplikasi", "2. App purpose")
    val privacy2Desc = Txt(
        "Aplikasi ini cocok untuk kreator konten AI yang ingin menganalisis dan menyempurnakan media gambar serta video.",
        "This app suits AI content creators analyzing and refining their image and video media."
    )
    val privacy3 = Txt("3. Diamond & iklan", "3. Diamonds & ads")
    val privacy3Desc = Txt(
        "Diamond didapat lewat iklan reward opsional dan dipakai untuk memproses media. Tidak ada transaksi uang nyata.",
        "Diamonds come from optional rewarded ads and are spent on processing media. No real-money transactions."
    )
    val rewardTitle = Txt("Hadiah Diamond", "Diamond Rewards")
    val rewardHeading = Txt("Tambah Diamond melalui iklan", "Earn Diamonds by watching ads")
    val rewardDesc = Txt(
        "Setiap iklan berdurasi 60 detik. Reward hanya diberikan setelah iklan terverifikasi selesai.",
        "Each ad runs 60 seconds. Rewards are only granted once the ad is verified complete."
    )
    val rewardRow1 = Txt("Iklan 1–9", "Ads 1–9")
    val rewardRow1v = Txt("5 Diamond / iklan", "5 Diamonds / ad")
    val rewardRow2 = Txt("Iklan ke-10", "10th ad")
    val rewardRow2v = Txt("25 Diamond", "25 Diamonds")
    val rewardRow3 = Txt("Hadiah pengguna baru", "New user bonus")
    val rewardRow3v = Txt("10 Diamond", "10 Diamonds")
    val rewardFootnote = Txt(
        "Reward hanya ditambahkan setelah iklan benar-benar selesai ditonton.",
        "Diamonds are only added once the ad is fully watched."
    )
    val watchAdBtn = Txt("TONTON IKLAN", "WATCH AD")
    val dailyLimitBtn = Txt("BATAS HARIAN TERCAPAI", "DAILY LIMIT REACHED")
    val todayProgress = Txt("Hari ini", "Today")
    val insecureTitle = Txt("Perangkat Tidak Didukung", "Device Not Supported")
    val insecureRoot = Txt(
        "Akses root terdeteksi di perangkat ini. Untuk menjaga keamanan data Diamond, aplikasi tidak dapat dibuka.",
        "Root access detected on this device. To protect your Diamond data, the app can't be opened."
    )
    val insecureGG = Txt(
        "Alat modifikasi memori terdeteksi berjalan di perangkat ini. Untuk menjaga keamanan data Diamond, aplikasi tidak dapat dibuka.",
        "A memory-editing tool was detected running on this device. To protect your Diamond data, the app can't be opened."
    )
    val insecureExit = Txt("TUTUP APLIKASI", "CLOSE APP")
}
