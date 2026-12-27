package dideteksi.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Overlay animasi 0-100% untuk analisis/proses/ekspor, native (Canvas), tanpa HTML. */
@Composable
fun ProcessingOverlay(visible: Boolean, progress: Int, label: String) {
    if (!visible) return
    val animated = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        animated.animateTo(progress / 100f, animationSpec = tween(durationMillis = 220))
    }
    Box(Modifier.fillMaxSize().background(Color(0xCC060912)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = size.minDimension * 0.065f
                    drawArc(
                        color = Color(0xFF222B47), startAngle = -90f, sweepAngle = 360f, useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color(0xFF12D6E8), startAngle = -90f, sweepAngle = 360f * animated.value, useCenter = false,
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text("${(animated.value * 100).toInt()}%", color = Color.White, fontSize = 30.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            Text(label, color = Color.White.copy(alpha = .85f), fontSize = 13.sp)
        }
    }
}
