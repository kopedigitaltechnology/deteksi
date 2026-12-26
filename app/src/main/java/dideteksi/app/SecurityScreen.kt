package dideteksi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Ditampilkan sebagai pengganti seluruh UI saat root atau alat modifikasi memori terdeteksi. */
@Composable
fun SecurityScreen(rooted: Boolean, lang: Lang = Lang.ID, onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(Ic.Warning, color = Color(0xFFFF6B6B), size = 72.dp)
            Spacer(Modifier.height(20.dp))
            Text(Str.insecureTitle.of(lang), color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(
                if (rooted) Str.insecureRoot.of(lang) else Str.insecureGG.of(lang),
                color = Color(0xFF98A4C2), fontSize = 13.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(Str.insecureExit.of(lang), fontWeight = FontWeight.Bold) }
        }
    }
}
