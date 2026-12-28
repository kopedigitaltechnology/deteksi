package dideteksi.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.PopupPositionProvider
import androidx.exifinterface.media.ExifInterface

const val LIMIT_MSG = "Anda telah mencapai batas, silakan tonton lagi di hari besok. Terima kasih."
private val Glow = Brush.verticalGradient(listOf(Color(0xFF2E1275), Color(0xFF07051F)))

object TopCenterPos : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize) =
        IntOffset((windowSize.width - popupContentSize.width) / 2, windowSize.height / 14)
}

fun originInfo(ctx: Context, u: Uri, image: Boolean, name: String, r: ScanResult): Map<String, String> {
    val n = name.lowercase()
    val camera = listOfNotNull(r.meta["Make"], r.meta["Model"]).joinToString(" ")
    var screen = false
    var gps: DoubleArray? = null
    if (image) runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, o) }
        val d = ctx.resources.displayMetrics
        screen = minOf(o.outWidth, o.outHeight) == minOf(d.widthPixels, d.heightPixels) &&
            maxOf(o.outWidth, o.outHeight) - maxOf(d.widthPixels, d.heightPixels) in 0..250
        gps = ctx.contentResolver.openInputStream(u)!!.use { ExifInterface(it).latLong }
    }
    val kind = when {
        "screenshot" in n || "tangkapan" in n -> "Tangkapan layar"
        Regex("screen.?record|rekaman.?layar|scrnrec").containsMatchIn(n) -> "Rekaman layar"
        camera.isNotEmpty() -> "Dari kamera"
        screen -> "Kemungkinan tangkapan layar"
        else -> "Tidak dapat dipastikan"
    }
    val apps = r.marks.filter { it.startsWith("APP: ") }.map { it.removePrefix("APP: ") }.distinctBy { it.lowercase() }
    return linkedMapOf(
        "Jenis media" to kind,
        "Waktu dibuat" to (r.meta["DateTimeOriginal"] ?: r.meta["DateTime"] ?: r.meta["Tanggal"] ?: "Tidak tersimpan"),
        "Lokasi" to (gps?.joinToString(", ") ?: r.meta["Lokasi"] ?: "Tidak tersimpan / disembunyikan Android"),
        "Perangkat" to camera.ifEmpty { "Tidak tersimpan" },
        "Jejak aplikasi edit" to apps.joinToString(", ").ifEmpty { r.meta["Software"] ?: "Tidak ada jejak (belum tentu asli)" }
    )
}

@Composable
private fun GlowButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().height(54.dp), enabled = enabled, shape = RoundedCornerShape(30.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7A3CFF), contentColor = Color.White,
            disabledContainerColor = Color(0xFF2E2670))) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun NeedDiamond(state: AppState) {
    var busy by remember { mutableStateOf(false) }
    val pop = remember { Animatable(.5f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = .45f)) }
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(.9f, 1.12f,
        infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "p")
    Dialog(onDismissRequest = { state.needDiamond = false }) {
        Column(Modifier.scale(pop.value).clip(RoundedCornerShape(28.dp)).background(Glow).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(Ic.Diamond, color = Color(0xFF4FD8FF), size = 64.dp, modifier = Modifier.scale(pulse))
            Spacer(Modifier.height(16.dp))
            val can = state.rewardInfo.canWatch
            Text(if (can) "Diamond Anda tidak cukup, tonton iklan untuk mendapatkan diamond." else LIMIT_MSG,
                color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            if (can) GlowButton(if (busy) "Memuat iklan..." else "Tonton Iklan", !busy) {
                busy = true; state.watchAd { state.needDiamond = false }
            }
            TextButton({ state.needDiamond = false }) { Text("Tutup", color = Color.White) }
        }
    }
}

private val pages = listOf(
    "Selamat Datang di AI Detection Remover!" to "Terima kasih telah bergabung bersama kami!\nAI Detection Remover hadir untuk membantu Anda menganalisis dan mengolah konten AI dengan pengalaman yang mudah, praktis, dan nyaman.",
    "Apa yang bisa Anda lakukan?" to "Analisis dan pengolahan gambar Anda\nPengolahan konten video Anda\nDan... hapus deteksinya.\nNikmati fitur aplikasi dengan mudah.\nKumpulkan Diamond melalui hadiah yang tersedia.\nKami berharap AI Detection Remover dapat menjadi teman produktif dalam perjalanan kreativitas Anda.",
    "Hadiah Pengguna Baru" to "Sebagai bentuk sambutan, kami memberikan 10 Diamond GRATIS untuk memulai pengalaman pertama Anda."
)

@Composable
fun Onboarding(onDone: () -> Unit) {
    var page by remember { mutableStateOf(0) }
    var opened by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(Glow).pointerInput(Unit) { detectTapGestures { } }.safeDrawingPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        AnimatedContent(page, transitionSpec = {
            (slideInHorizontally(tween(450)) { it } + fadeIn(tween(450))) togetherWith (slideOutHorizontally(tween(300)) { -it } + fadeOut())
        }, label = "page") { p ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(pages[p].first, color = Color(0xFFC9A8FF), fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Text(pages[p].second, color = Color.White, fontSize = 14.sp, lineHeight = 22.sp, textAlign = TextAlign.Center)
            }
        }
        if (page == 2) GiftBox(opened)
        Spacer(Modifier.height(24.dp))
        if (page == 2 && !opened) { GlowButton("Buka Hadiah") { opened = true }; Spacer(Modifier.height(10.dp)) }
        GlowButton(if (page < 2) "Lanjutkan" else "Mulai", page < 2 || opened) { if (page < 2) page++ else onDone() }
    }
}

@Composable
private fun GiftBox(opened: Boolean) {
    val t by animateFloatAsState(if (opened) 1f else 0f, tween(1100, easing = FastOutSlowInEasing), label = "open")
    val shake by rememberInfiniteTransition(label = "s").animateFloat(-6f, 6f,
        infiniteRepeatable(tween(350), RepeatMode.Reverse), label = "s")
    Canvas(Modifier.padding(top = 20.dp).size(200.dp)) {
        val w = size.width; val c = Offset(w / 2, w * .55f)
        val gold = Color(0xFFFFCF4A); val violet = Color(0xFF8B4DFF)
        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = .6f * t), Color.Transparent), c, w * .6f), w * .6f, c)
        repeat(14) { i ->
            val a = i * 6.283f / 14
            val at = c + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * (w * .55f * t)
            drawCircle(if (i % 2 == 0) gold else Color(0xFF4FD8FF), w * .025f * t, at)
        }
        translate(left = if (opened) 0f else shake) {
            drawRoundRect(violet, Offset(w * .25f, w * .5f), Size(w * .5f, w * .4f), CornerRadius(20f))
            drawRect(gold, Offset(w * .46f, w * .5f), Size(w * .08f, w * .4f))
            translate(top = -w * .3f * t, left = w * .18f * t) {
                drawRoundRect(Color(0xFFA56BFF), Offset(w * .21f, w * .4f), Size(w * .58f, w * .12f), CornerRadius(14f))
                drawCircle(gold, w * .06f, Offset(w * .43f, w * .37f))
                drawCircle(gold, w * .06f, Offset(w * .57f, w * .37f))
            }
        }
    }
    if (opened) Text("+${(t * 10).toInt()} Diamond", color = Color(0xFF4FD8FF), fontSize = 28.sp, fontWeight = FontWeight.Black, modifier = Modifier.scale(.5f + t / 2))
}
