package dideteksi.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/** Ikon garis khas (digambar langsung, bukan paket ikon generik) — konsisten dengan tampilan aplikasi. */
enum class Ic { Upload, Home, Gift, Gear, Close, Play, Wave, Diamond, Warning }

@Composable
fun LineIcon(ic: Ic, color: Color, size: Dp = 22.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (ic) {
            Ic.Upload -> {
                drawLine(color, Offset(w * 0.5f, h * 0.80f), Offset(w * 0.5f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.26f, h * 0.46f), Offset(w * 0.5f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.74f, h * 0.46f), Offset(w * 0.5f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.80f), Offset(w * 0.16f, h * 0.90f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.84f, h * 0.80f), Offset(w * 0.84f, h * 0.90f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.16f, h * 0.90f), Offset(w * 0.84f, h * 0.90f), sw, StrokeCap.Round)
            }
            Ic.Home -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.52f)
                    lineTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.92f, h * 0.52f)
                }
                drawPath(p, color, style = stroke)
                drawLine(color, Offset(w * 0.18f, h * 0.46f), Offset(w * 0.18f, h * 0.88f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.82f, h * 0.46f), Offset(w * 0.82f, h * 0.88f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.18f, h * 0.88f), Offset(w * 0.82f, h * 0.88f), sw, StrokeCap.Round)
            }
            Ic.Gift -> {
                drawRoundRect(color, topLeft = Offset(w * 0.14f, h * 0.40f), size = Size(w * 0.72f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.05f), style = stroke)
                drawLine(color, Offset(w * 0.08f, h * 0.40f), Offset(w * 0.92f, h * 0.40f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.5f, h * 0.40f), Offset(w * 0.5f, h * 0.86f), sw, StrokeCap.Round)
                drawCircle(color, radius = w * 0.1f, center = Offset(w * 0.37f, h * 0.24f), style = Stroke(sw * 0.85f))
                drawCircle(color, radius = w * 0.1f, center = Offset(w * 0.63f, h * 0.24f), style = Stroke(sw * 0.85f))
            }
            Ic.Gear -> {
                val cx = w * 0.5f; val cy = h * 0.5f; val r = w * 0.2f
                drawCircle(color, radius = r, center = Offset(cx, cy), style = Stroke(sw))
                drawCircle(color, radius = r * 0.4f, center = Offset(cx, cy), style = Stroke(sw * 0.8f))
                for (i in 0 until 8) {
                    val a = (i * (Math.PI * 2 / 8)).toFloat()
                    val x1 = cx + cos(a) * r * 1.28f; val y1 = cy + sin(a) * r * 1.28f
                    val x2 = cx + cos(a) * r * 1.58f; val y2 = cy + sin(a) * r * 1.58f
                    drawLine(color, Offset(x1, y1), Offset(x2, y2), sw, StrokeCap.Round)
                }
            }
            Ic.Close -> {
                drawLine(color, Offset(w * 0.26f, h * 0.26f), Offset(w * 0.74f, h * 0.74f), sw, StrokeCap.Round)
                drawLine(color, Offset(w * 0.74f, h * 0.26f), Offset(w * 0.26f, h * 0.74f), sw, StrokeCap.Round)
            }
            Ic.Play -> {
                val p = Path().apply {
                    moveTo(w * 0.32f, h * 0.20f); lineTo(w * 0.32f, h * 0.80f); lineTo(w * 0.82f, h * 0.5f); close()
                }
                drawPath(p, color)
            }
            Ic.Wave -> {
                val p = Path().apply {
                    moveTo(w * 0.05f, h * 0.5f); lineTo(w * 0.26f, h * 0.5f); lineTo(w * 0.38f, h * 0.18f)
                    lineTo(w * 0.52f, h * 0.82f); lineTo(w * 0.64f, h * 0.5f); lineTo(w * 0.95f, h * 0.5f)
                }
                drawPath(p, color, style = stroke)
            }
            Ic.Diamond -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.87f, h * 0.4f); lineTo(w * 0.5f, h * 0.93f)
                    lineTo(w * 0.13f, h * 0.4f); close()
                    moveTo(w * 0.13f, h * 0.4f); lineTo(w * 0.87f, h * 0.4f)
                }
                drawPath(p, color, style = stroke)
            }
            Ic.Warning -> {
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.08f); lineTo(w * 0.94f, h * 0.86f); lineTo(w * 0.06f, h * 0.86f); close()
                }
                drawPath(p, color, style = stroke)
                drawLine(color, Offset(w * 0.5f, h * 0.38f), Offset(w * 0.5f, h * 0.62f), sw, StrokeCap.Round)
                drawCircle(color, radius = sw * 0.65f, center = Offset(w * 0.5f, h * 0.73f))
            }
        }
    }
}
