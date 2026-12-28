package dideteksi.app

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.VideoView
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.delay

private val Night = Brush.verticalGradient(listOf(Color(0xFF35128A), Color(0xFF12073F), Color(0xFF05031A)))
private val Hot = Brush.horizontalGradient(listOf(Color(0xFFB026FF), Color(0xFF1D4BFF)))
private val Gold = Color(0xFFFFC93C)
private val Aqua = Color(0xFF4FD8FF)

/** Hanya fakta yang benar-benar terbaca dari file. Tidak ada tebakan. */
fun originInfo(ctx: Context, u: Uri, image: Boolean, name: String, r: ScanResult): Map<String, String> {
    val path = runCatching {
        ctx.contentResolver.query(u, arrayOf("relative_path"), null, null, null)!!.use { it.moveToFirst(); it.getString(0) }
    }.getOrNull().orEmpty()
    val n = (path + name).lowercase()
    var gps: DoubleArray? = null
    if (image) runCatching {
        val src = if (Build.VERSION.SDK_INT >= 29) runCatching {
            MediaStore.setRequireOriginal(u).also { ctx.contentResolver.openInputStream(it)!!.close() }
        }.getOrDefault(u) else u
        gps = ctx.contentResolver.openInputStream(src)!!.use { ExifInterface(it).latLong }
    }
    val out = linkedMapOf<String, String>()
    if ("screenshot" in n) out["Jenis media"] = "Tangkapan layar"
    if (Regex("screen[ _]?record").containsMatchIn(n)) out["Jenis media"] = "Rekaman layar"
    (r.meta["DateTimeOriginal"] ?: r.meta["DateTime"] ?: r.meta["Tanggal"])?.let { out["Waktu dibuat"] = it }
    (gps?.joinToString(", ") ?: r.meta["Lokasi"])?.let { out["Lokasi"] = it }
    val cam = listOfNotNull(r.meta["Make"], r.meta["Model"]).joinToString(" ")
    if (cam.isNotBlank()) out["Perangkat"] = cam
    val apps = r.marks.filter { it.startsWith("APP: ") }.map { it.removePrefix("APP: ") }.distinctBy { it.lowercase() }
        .joinToString(", ").ifEmpty { r.meta["Software"].orEmpty() }
    if (apps.isNotBlank()) out["Aplikasi"] = apps
    val ai = r.marks.filterNot { it.startsWith("APP: ") }.joinToString(", ")
    if (ai.isNotBlank()) out["Jejak AI"] = ai
    return out
}

@Composable
fun Reveal(wait: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(wait.toLong()); a.animateTo(1f, spring(.65f, 180f)) }
    Box(modifier.graphicsLayer {
        alpha = a.value.coerceIn(0f, 1f); translationY = (1f - a.value) * 90f
        val s = .8f + .2f * a.value; scaleX = s; scaleY = s
    }, contentAlignment = Alignment.Center) { content() }
}

@Composable
private fun Tx(t: String, size: Int = 14, bold: Boolean = false, color: Color = Color.White) =
    Text(t, color = color, fontSize = size.sp, lineHeight = (size + 7).sp, textAlign = TextAlign.Center,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun NeonButton(text: String, onClick: () -> Unit) =
    Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(30.dp)).background(Hot).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Tx(text, 15, true) }

@Composable
private fun Headline(small: String, big: String) {
    val x by rememberInfiniteTransition(label = "h").animateFloat(0f, 900f,
        infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse), label = "h")
    Reveal(0) { Tx(small, 18, true, Color(0xFFD5CCFF)) }
    big.split(" ").forEachIndexed { i, word ->
        Reveal(180 + i * 180) {
            Text(word, fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Black, style = TextStyle(
                brush = Brush.linearGradient(listOf(Color.White, Color(0xFFD9A0FF), Aqua), Offset(x - 400f, 0f), Offset(x + 100f, 150f))))
        }
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun Line(i: Int, t: String) = Reveal(700 + i * 220, Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .08f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(Hot), contentAlignment = Alignment.Center) { Tx("${i + 1}", 12, true) }
        Text(t, Modifier.padding(start = 12.dp), color = Color.White, fontSize = 13.sp)
    }
}

@Composable
fun Onboarding(onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    var opened by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Night).pointerInput(Unit) { detectTapGestures { } }.safeDrawingPadding().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(3) { Box(Modifier.animateContentSize().width(if (it == page) 30.dp else 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp))
                .background(if (it == page) Aqua else Color.White.copy(alpha = .25f))) }
        }
        AnimatedContent(page, Modifier.weight(1f), transitionSpec = {
            (fadeIn(tween(450, delayMillis = 200)) + scaleIn(tween(450, delayMillis = 200), .9f)) togetherWith fadeOut(tween(200))
        }, label = "page") { p ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                when (p) {
                    0 -> {
                        Headline("Selamat Datang di", "AI Detection Remover!")
                        Reveal(900) { Tx("Terima kasih telah bergabung bersama kami!", 15, true) }
                        Spacer(Modifier.height(10.dp))
                        Reveal(1200) { Tx("AI Detection Remover hadir untuk membantu Anda menganalisis dan mengolah konten AI dengan pengalaman yang mudah, praktis, dan nyaman.", color = Color(0xFFD5CCFF)) }
                    }
                    1 -> {
                        Headline("Apa yang bisa", "Anda lakukan?")
                        listOf("Analisis dan pengolahan gambar Anda", "Pengolahan konten video Anda", "Dan... hapus deteksinya",
                            "Nikmati fitur aplikasi dengan mudah", "Kumpulkan Diamond melalui hadiah yang tersedia").forEachIndexed { i, t -> Line(i, t) }
                        Reveal(1900) { Tx("Kami berharap AI Detection Remover dapat menjadi teman produktif dalam perjalanan kreativitas Anda.", 12, color = Color(0xFFD5CCFF)) }
                    }
                    else -> {
                        Headline("Hadiah", "Pengguna Baru")
                        Tx("Sebagai bentuk sambutan, kami memberikan 10 Diamond GRATIS untuk memulai pengalaman pertama Anda.", 13)
                        GiftBox(opened)
                    }
                }
            }
        }
        NeonButton(if (page < 2) "Lanjutkan" else if (opened) "Mulai" else "Buka Hadiah") {
            if (page < 2) page++ else if (!opened) opened = true else onDone()
        }
    }
}

@Composable
private fun GiftBox(opened: Boolean) {
    val t by animateFloatAsState(if (opened) 1f else 0f, tween(1300, easing = FastOutSlowInEasing), label = "t")
    val loop = rememberInfiniteTransition(label = "g")
    val spin by loop.animateFloat(0f, 360f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "spin")
    val beat by loop.animateFloat(.96f, 1.04f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "beat")
    Box(Modifier.padding(top = 12.dp).size(240.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            rotate(spin) {
                repeat(12) { i -> rotate(i * 30f) { drawArc(Gold.copy(alpha = .10f + .12f * t), -6f, 12f, true) } }
            }
            drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .35f + .4f * t), Color.Transparent), center, w * .48f), w * .48f)
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFFC05CFF), Color(0xFF3A16B8))), Offset(w * .23f, w * .50f), Size(w * .54f, w * .36f), CornerRadius(26f))
            drawRect(Brush.verticalGradient(listOf(Color(0xFFFFE9A0), Color(0xFFE79A12))), Offset(w * .46f, w * .50f), Size(w * .08f, w * .36f))
            translate(top = -w * .24f * t) {
                rotate(-16f * t) {
                    drawRoundRect(Brush.linearGradient(listOf(Color(0xFFE08BFF), Color(0xFF6B2BE8))), Offset(w * .19f, w * .40f), Size(w * .62f, w * .12f), CornerRadius(18f))
                    drawRect(Gold, Offset(w * .455f, w * .40f), Size(w * .09f, w * .12f))
                    listOf(-28f to .34f, 28f to .50f).forEach { (deg, x) ->
                        rotate(deg, Offset(w * (x + .08f), w * .36f)) {
                            drawOval(Gold, Offset(w * x, w * .32f), Size(w * .16f, w * .08f), style = androidx.compose.ui.graphics.drawscope.Stroke(w * .025f))
                        }
                    }
                }
            }
            if (t > 0f) repeat(40) { i ->
                val a = i * 2.399f
                val d = w * (.20f + .27f * ((i * 7) % 10) / 10f) * t
                val at = center + Offset(kotlin.math.cos(a) * d, kotlin.math.sin(a) * d)
                rotate(spin * 4 + i * 23f, at) { drawRect(listOf(Gold, Aqua, Color(0xFFFF6BD0))[i % 3], at, Size(w * .03f * t, w * .015f * t)) }
            }
        }
        if (!opened) Box(Modifier.offset(y = 44.dp).graphicsLayer { scaleX = beat; scaleY = beat }.clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF12073F)).border(1.5.dp, Gold, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 4.dp)) {
            Tx("KEJUTAN", 15, true, Gold)
        }
    }
    Box(Modifier.height(56.dp), contentAlignment = Alignment.Center) {
        if (opened) Reveal(700) { Tx("+10 Diamond", 30, true, Aqua) }
    }
}

@Composable
private fun Panel(onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Dialog(onDismissRequest = onClose) {
    Reveal(0) {
        Column(Modifier.clip(RoundedCornerShape(30.dp)).background(Night).border(1.5.dp, Hot, RoundedCornerShape(30.dp))
            .verticalScroll(rememberScrollState()).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

@Composable
fun GuideDialog(onClose: () -> Unit) = Panel(onClose) {
    Tx("Panduan", 24, true)
    Spacer(Modifier.height(10.dp))
    listOf("Ketuk Pilih File, lalu izinkan akses galeri", "Tunggu pemindaian otomatis", "Tekan Hapus Deteksi AI (memakai Diamond)", "Ekspor hasilnya")
        .forEachIndexed { i, t -> Line(i, t) }
    Spacer(Modifier.height(10.dp))
    NeonButton("Mengerti", onClose)
}

@Composable
fun PickDialog(state: AppState) = Panel({ state.askPick = false }) {
    Tx("Izin Akses Galeri", 22, true)
    Spacer(Modifier.height(8.dp))
    Tx("Izinkan aplikasi mengakses media Anda untuk membuka galeri.", color = Color(0xFFD5CCFF))
    Spacer(Modifier.height(16.dp))
    NeonButton("Izinkan, pilih foto") { state.openGallery(false) }
    Spacer(Modifier.height(10.dp))
    NeonButton("Izinkan, pilih video") { state.openGallery(true) }
    TextButton({ state.askPick = false }) { Tx("Batal") }
}

/** Pemutar video bawaan Android (VideoView), tanpa WebView. */
@Composable
fun VideoPlayer(u: Uri) = key(u) {
    var ratio by remember { mutableStateOf(16f / 9f) }
    var playing by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<VideoView?>(null) }
    var pos by remember { mutableStateOf(0f) }
    LaunchedEffect(playing) {
        while (playing) { view?.let { pos = it.currentPosition / it.duration.coerceAtLeast(1).toFloat() }; delay(200) }
    }
    Box(Modifier.heightIn(max = 520.dp).aspectRatio(ratio).clickable {
        view?.let { if (it.isPlaying) { it.pause(); playing = false } else { it.start(); playing = true } }
    }, contentAlignment = Alignment.Center) {
        AndroidView(factory = { ctx ->
            VideoView(ctx).apply {
                setOnPreparedListener { mp -> if (mp.videoHeight > 0) ratio = mp.videoWidth.toFloat() / mp.videoHeight; playing = false; seekTo(1) }
                setOnCompletionListener { playing = false; pos = 1f }
                setVideoURI(u)
                view = this
            }
        }, modifier = Modifier.fillMaxSize())
        if (!playing) Box(Modifier.size(60.dp).clip(RoundedCornerShape(30.dp)).background(Hot), contentAlignment = Alignment.Center) {
            LineIcon(Ic.Play, color = Color.White, size = 24.dp)
        }
        LinearProgressIndicator(progress = { pos }, modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(), color = Aqua)
    }
}
