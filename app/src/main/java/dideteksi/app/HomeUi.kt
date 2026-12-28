package dideteksi.app

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*

private val Neon = Brush.horizontalGradient(listOf(Color(0xFFB026FF), Color(0xFF1D4BFF)))
private val Edge = Brush.linearGradient(listOf(Color(0xFFC77DFF), Color(0xFF3D5BFF)))
private val Soft = Color(0xFFD5CCFF)
private val Gold = Color(0xFFFFC93C)

private fun Modifier.glass(r: Dp) = clip(RoundedCornerShape(r)).background(Color(0xE60C0830)).border(1.5.dp, Edge, RoundedCornerShape(r))

@Composable
private fun Label(t: String, size: Int = 12, bold: Boolean = true, color: Color = Color.White, modifier: Modifier = Modifier) =
    Text(t, modifier, color = color, fontSize = size.sp, lineHeight = (size + 5).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

@Composable
fun Waves() = Canvas(Modifier.fillMaxSize().background(Color(0xFF05031A))) {
    val w = size.width; val h = size.height
    listOf(.08f, .42f, .84f).forEach { y ->
        val p = Path().apply { moveTo(-50f, h * y + 120f); cubicTo(w * .3f, h * y - 150f, w * .6f, h * y + 190f, w + 50f, h * y - 110f) }
        listOf(150f to .07f, 60f to .11f, 5f to .7f).forEach { (thick, a) -> drawPath(p, Edge, alpha = a, style = Stroke(thick)) }
    }
}

@Composable
private fun Glyph(kind: Int, color: Color, s: Dp = 28.dp) = Canvas(Modifier.size(s)) {
    val w = size.width
    val pts = when (kind) {
        0 -> listOf(.04f to .22f, .3f to .48f, .5f to .1f, .7f to .48f, .96f to .22f, .84f to .86f, .16f to .86f)
        1 -> listOf(.5f to .02f, .92f to .18f, .85f to .68f, .5f to .98f, .15f to .68f, .08f to .18f)
        else -> listOf(.62f to 0f, .18f to .58f, .46f to .58f, .36f to 1f, .84f to .38f, .55f to .38f)
    }
    val p = Path()
    pts.forEachIndexed { i, (x, y) -> if (i == 0) p.moveTo(x * w, y * w) else p.lineTo(x * w, y * w) }
    p.close(); drawPath(p, color)
    if (kind == 1) {
        drawLine(Color.White, Offset(w * .3f, w * .48f), Offset(w * .45f, w * .63f), w * .09f)
        drawLine(Color.White, Offset(w * .45f, w * .63f), Offset(w * .72f, w * .34f), w * .09f)
    }
}

@Composable
private fun Pill(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier.glass(28.dp).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)

@Composable
fun HomeHeader(state: AppState, onReward: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Column(Modifier.weight(1f)) {
            Label("AI Detection", 27)
            Text("Remover", fontSize = 32.sp, fontWeight = FontWeight.Black,
                style = TextStyle(brush = Brush.horizontalGradient(listOf(Color(0xFFD9A0FF), Color(0xFF4F7BFF)))))
            Label("Analisis dan penghapusan\ndeteksi AI", 13, false, Soft)
        }
        Pill(onReward) {
            Glyph(0, Gold)
            Column(Modifier.padding(horizontal = 10.dp)) { Label("Saldo"); Label("${state.diamonds}", 16) }
            Label("+", 20)
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Pill(onReward, Modifier.weight(1f).height(54.dp)) {
            Glyph(0, Gold, 24.dp)
            Label("Saldo Anda", 11, modifier = Modifier.weight(1f).padding(start = 6.dp))
            LineIcon(Ic.Diamond, Color(0xFF4FD8FF), 18.dp)
            Label(" ${state.diamonds}  ›", 15)
        }
        Pill(onReward, Modifier.weight(1f).height(54.dp)) {
            LineIcon(Ic.Gift, Color(0xFFC77DFF), 26.dp)
            val i = state.rewardInfo
            Label(if (i.canWatch) "Tonton Iklan\nDapat ${i.nextAmount}" else "Batas hari ini\ntercapai", 11,
                modifier = Modifier.weight(1f).padding(start = 8.dp))
            Label("›", 18)
        }
    }
}

@Composable
private fun MediaArt() {
    val f by rememberInfiniteTransition(label = "f").animateFloat(-5f, 5f,
        infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "f")
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val u = size.height / 150f
        val mid = center
        fun at(x: Float, y: Float) = Offset(mid.x + x * u, mid.y + (y + f) * u)
        fun shape(color: Color, vararg xy: Float) {
            val path = Path(); val p = xy.toList().chunked(2).map { at(it[0], it[1]) }; path.moveTo(p[0].x, p[0].y); p.drop(1).forEach { path.lineTo(it.x, it.y) }
            path.close(); drawPath(path, color)
        }
        drawOval(Edge, Offset(mid.x - 140 * u, mid.y - 12 * u), Size(280 * u, 70 * u), style = Stroke(3 * u))
        rotate(-12f, at(-48f, -10f)) {
            drawRoundRect(Color(0xFF2F6BFF), at(-96f, -56f), Size(96 * u, 90 * u), CornerRadius(14 * u))
            drawCircle(Color(0xFFFFB84A), 9 * u, at(-22f, -36f))
            shape(Color(0xFF14246B), -90f, 26f, -60f, -14f, -38f, 12f, -26f, 0f, -6f, 26f)
        }
        rotate(12f, at(50f, -10f)) {
            drawRoundRect(Color(0xFF16123A), at(4f, -46f), Size(96 * u, 80 * u), CornerRadius(10 * u))
            repeat(4) { n -> val x = 6f + n * 24f; shape(Color.White, x, -62f, x + 12f, -62f, x + 22f, -46f, x + 10f, -46f) }
            shape(Color.White, 52f, -22f, 78f, -8f, 52f, 6f)
        }
        drawCircle(Neon, 34 * u, at(0f, 20f))
        drawLine(Color.White, at(0f, 36f), at(0f, 6f), 7 * u)
        shape(Color.White, -15f, 17f, 0f, 0f, 15f, 17f)
    }
}

@Composable
fun InputCard(state: AppState, onGuide: () -> Unit) {
    Column(Modifier.fillMaxWidth().glass(30.dp).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LineIcon(Ic.Upload, Color.White, 30.dp)
            Label("Input Media", 18, modifier = Modifier.weight(1f).padding(start = 10.dp))
            Pill(onGuide) { Label("?   Panduan   ›") }
        }
        Column(
            Modifier.padding(top = 12.dp).fillMaxWidth().clickable { state.pickMedia() }.drawBehind {
                drawRoundRect(Color(0xFF8A7CFF), cornerRadius = CornerRadius(60f),
                    style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))))
            }.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MediaArt()
            Label("Ketuk untuk memilih media", 18)
            Text("Pilih foto atau video dari perangkat Anda.\nAnalisis berjalan otomatis dan cepat.",
                color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
            Box(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(30.dp)).background(Neon)
                .border(1.5.dp, Edge, RoundedCornerShape(30.dp)).clickable { state.pickMedia() },
                contentAlignment = Alignment.Center) { Label("PILIH FILE   ›", 16) }
        }
    }
}

@Composable
private fun RowScope.Feature(title: String, desc: String, icon: @Composable () -> Unit) =
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
        icon()
        Label(title, 11, modifier = Modifier.padding(top = 6.dp))
        Text(desc, color = Soft, fontSize = 10.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    }

@Composable
fun Features() = Row(Modifier.fillMaxWidth().glass(24.dp).padding(vertical = 14.dp)) {
    Feature("Privasi Terjamin", "Proses lokal\n(tanpa server)") { Glyph(1, Color(0xFF14C9A8)) }
    Feature("Proses Super Cepat", "Hasil dalam\nhitungan detik") { Glyph(2, Gold) }
    Feature("Kualitas HD", "Output jernih\n& natural") { LineIcon(Ic.Diamond, Color(0xFFB45CFF), 28.dp) }
}

@Composable
fun InfoCard(onDetail: () -> Unit) = Row(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Soft).clickable(onClick = onDetail).padding(16.dp),
    verticalAlignment = Alignment.CenterVertically
) {
    Row(verticalAlignment = Alignment.Bottom) {
        listOf(22, 34, 28).forEach { Box(Modifier.padding(end = 3.dp).width(7.dp).height(it.dp).background(Color(0xFF5B2BE0))) }
    }
    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
        Label("Informasi Aplikasi", 15, color = Color(0xFF140B45))
        Label("Pilih media untuk melihat informasi analisis", 11, false, Color(0xFF140B45))
    }
    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Neon).padding(horizontal = 10.dp, vertical = 8.dp)) { Label("Lihat Detail ›", 11) }
}

@Composable
fun BottomNav(lang: Lang, onHome: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).fillMaxWidth().glass(30.dp).padding(8.dp)) {
        NavItem(Ic.Home, Str.navHome.of(lang), true, onHome)
        NavItem(Ic.Gear, Str.navSettings.of(lang), false, onSettings)
    }
}

@Composable
private fun RowScope.NavItem(ic: Ic, label: String, on: Boolean, onClick: () -> Unit) = Column(
    Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(if (on) Color(0xFF26157A) else Color.Transparent)
        .clickable(onClick = onClick).padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally
) {
    LineIcon(ic, Color.White, 22.dp)
    Label(label)
}
