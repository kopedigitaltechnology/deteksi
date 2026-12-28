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
            LineIcon(Ic.Diamond, color = Color(0xFF4FD8FF), size = 64.dp, modifier = Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse })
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

