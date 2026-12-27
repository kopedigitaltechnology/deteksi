package dideteksi.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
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

/**
 * Ditampilkan saat sertifikat penandatanganan TIDAK cocok dengan yang diharapkan
 * (BuildConfig.EXPECTED_SIG_SHA256). Ini sengaja bukan crash diam-diam: 99% kasus nyatanya
 * bukan pembajakan, tapi GitHub Secrets (keystore) dan app/build.gradle yang belum sinkron
 * setelah kunci diganti. Menampilkan kedua sidik jari membuat itu langsung kelihatan.
 */
@Composable
fun SignatureMismatchScreen(expected: String, actual: String?, lang: Lang = Lang.ID, onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(Ic.Warning, color = Color(0xFFFFC56B), size = 60.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                "Sidik Jari Sertifikat Tidak Cocok", color = Color.White, fontSize = 18.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Kemungkinan besar GitHub Secrets (keystore) dan EXPECTED_SIG_SHA256 di " +
                    "app/build.gradle belum sama. Cocokkan dua nilai di bawah ini.",
                color = Color(0xFF98A4C2), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            SelectionContainer {
                Column {
                    HashBox("Diharapkan (di build.gradle)", expected)
                    Spacer(Modifier.height(10.dp))
                    HashBox("Sebenarnya (sertifikat APK ini)", actual ?: "(tidak terbaca)")
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(Str.insecureExit.of(lang), fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * Jaring pengaman terakhir di MainActivity.onCreate: kalau ada error tak terduga yang belum
 * kepikiran (bukan root/GameGuardian/sertifikat), tampilkan ini alih-alih force-close diam-diam,
 * supaya pesan errornya bisa difoto dan dikirim untuk diperbaiki.
 */
@Composable
fun CrashDiagnosisScreen(t: Throwable, lang: Lang = Lang.ID, onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(Ic.Warning, color = Color(0xFFFF6B6B), size = 56.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "Ada Error Saat Membuka Aplikasi", color = Color.White, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Foto layar ini dan kirimkan supaya bisa diperbaiki.",
                color = Color(0xFF98A4C2), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            SelectionContainer {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF151C30)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            t::class.qualifiedName ?: t.toString(), color = Color(0xFFFFC56B),
                            fontSize = 11.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            t.message ?: "(tanpa pesan)", color = Color.White,
                            fontSize = 11.sp, fontFamily = FontFamily.Monospace
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            t.stackTrace.take(6).joinToString("\n") { "  at $it" },
                            color = Color(0xFF98A4C2), fontSize = 9.sp, fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text(Str.insecureExit.of(lang), fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * Sama seperti CrashDiagnosisScreen, tapi untuk crash yang direkam CrashRecorder dari
 * peluncuran SEBELUMNYA (sudah berupa teks tersimpan, bukan objek Throwable yang masih hidup).
 */
@Composable
fun CrashDiagnosisTextScreen(text: String, lang: Lang = Lang.ID, onExit: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color(0xFF0B1020)).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(Ic.Warning, color = Color(0xFFFF6B6B), size = 56.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                "Aplikasi Sempat Berhenti Sendiri", color = Color.White, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Ini pesan error dari saat itu. Foto layar ini dan kirimkan.",
                color = Color(0xFF98A4C2), fontSize = 12.sp, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            SelectionContainer {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF151C30)) {
                    Text(
                        text, color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF)),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) { Text("LANJUTKAN", fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun HashBox(label: String, value: String) {
    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFF151C30)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = Color(0xFF98A4C2), fontSize = 11.sp)
            Spacer(Modifier.height(4.dp))
            Text(value, color = Color.White, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
        }
    }
}
