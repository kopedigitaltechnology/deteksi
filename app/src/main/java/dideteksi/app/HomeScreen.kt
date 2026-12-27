package dideteksi.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage

@Composable
fun AppRoot(state: AppState) {
    var showSettings by remember { mutableStateOf(false) }
    var showReward by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    // Kalau pengguna pindah ke tema Terang lewat Pengaturan, ikon status/navigation bar
    // ikut disesuaikan (gelap di atas terang), supaya tidak ada yang tidak terbaca.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !state.dark
            controller.isAppearanceLightNavigationBars = !state.dark
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                BottomNav(
                    lang = state.lang,
                    onHome = { showSettings = false; showReward = false },
                    onGift = { showReward = true },
                    onSettings = { showSettings = true }
                )
            }
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = 16.dp)
            ) {
                TopBar(state)
                Spacer(Modifier.height(4.dp))
                MediaCard(state)
                Spacer(Modifier.height(14.dp))
                ScanCard(state)
                Spacer(Modifier.height(24.dp))
            }
        }
        ProcessingOverlay(visible = state.overlayVisible, progress = state.overlayProgress, label = state.overlayLabel)
        ToastHost(state)
        if (showSettings) SettingsSheet(state, onDismiss = { showSettings = false }, onOpenPrivacy = { showSettings = false; showPrivacy = true })
        if (showReward) RewardSheet(state, onDismiss = { showReward = false })
        if (showPrivacy) PrivacySheet(state, onDismiss = { showPrivacy = false })
    }
}

@Composable
fun TopBar(state: AppState) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                // Sengaja BUKAN R.mipmap.ic_launcher: itu "adaptive icon" (XML, bukan gambar
                // polos), dan painterResource() Compose tidak mendukungnya — persis ini yang
                // menyebabkan "IllegalArgumentException: Only VectorDrawables and rasterized
                // asset types are supported" saat aplikasi baru mulai menggambar. ic_fg adalah
                // PNG polos (lapisan depan ikon yang sama), aman dipakai di sini.
                painter = painterResource(R.drawable.ic_fg), contentDescription = null,
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(10.dp))
            Text(Str.appName.of(state.lang), fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
        Row(
            Modifier.clip(RoundedCornerShape(30.dp)).background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LineIcon(Ic.Diamond, color = Color(0xFF4FD8FF), size = 15.dp)
            Spacer(Modifier.width(6.dp))
            Text("${state.diamonds}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun MediaCard(state: AppState) {
    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column {
            Column(Modifier.padding(18.dp, 16.dp, 18.dp, 0.dp)) {
                Text(Str.mediaInputTitle.of(state.lang), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(Str.mediaInputSub.of(state.lang), color = mutedColor(), fontSize = 12.sp)
            }
            Box(
                Modifier.padding(12.dp).fillMaxWidth().height(300.dp)
                    .clip(RoundedCornerShape(22.dp)).background(Color(0xFF060912))
            ) {
                val u = state.uri
                if (u == null) {
                    EmptyMediaPrompt(state)
                } else if (state.mime.startsWith("image/")) {
                    AsyncImage(model = u, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                } else {
                    VideoPreviewCard(state)
                }
            }
            if (state.uri != null) {
                Row(
                    Modifier.fillMaxWidth().padding(14.dp, 0.dp, 14.dp, 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(state.fileName, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            formatSize(state.fileSize) + " · " + (if (state.mime.startsWith("image/")) "Gambar" else "Video"),
                            fontSize = 11.sp, color = mutedColor()
                        )
                    }
                    TextButton(onClick = { state.pickMedia() }) {
                        Text(Str.pickOther.of(state.lang), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyMediaPrompt(state: AppState) {
    Column(
        Modifier.fillMaxSize().clickable { state.pickMedia() }.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LineIcon(Ic.Upload, color = Color(0xFF8B93FF), size = 52.dp)
        Spacer(Modifier.height(14.dp))
        Text(Str.dropTitle.of(state.lang), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(Str.dropDesc.of(state.lang), color = Color(0xFF98A4C2), fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Button(onClick = { state.pickMedia() }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF)),
            shape = RoundedCornerShape(16.dp)) {
            Text(Str.pickBtn.of(state.lang), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
fun VideoPreviewCard(state: AppState) {
    Box(Modifier.fillMaxSize().clickable { state.openVideoExternally() }) {
        val bmp = state.previewBitmap
        if (bmp != null) {
            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        Box(
            Modifier.align(Alignment.Center).size(58.dp).clip(CircleShape).background(Color.Black.copy(alpha = .5f)),
            contentAlignment = Alignment.Center
        ) { LineIcon(Ic.Play, color = Color.White, size = 24.dp) }
    }
}

@Composable
fun ScanCard(state: AppState) {
    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(Str.scannerTitle.of(state.lang), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(Str.scannerSub.of(state.lang), color = mutedColor(), fontSize = 12.sp)
            Spacer(Modifier.height(14.dp))
            StatusRow(state)
            if (state.uri != null) {
                Spacer(Modifier.height(4.dp))
                MetricRow(Str.formatLabel.of(state.lang), formatInfoLine(state))
                MetricRow(Str.metaLabel.of(state.lang), if (state.meta.isEmpty()) Str.none.of(state.lang) else state.meta.keys.joinToString(", "))
                MetricRow(Str.aiLabel.of(state.lang), if (state.marks.isEmpty()) Str.none.of(state.lang) else state.marks.joinToString(", "), last = state.sha == null)
                if (state.sha != null) MetricRow(Str.hashLabel.of(state.lang), state.sha ?: "", last = true)
                Spacer(Modifier.height(16.dp))
                ActionButtons(state)
                Spacer(Modifier.height(10.dp))
                Text(Str.noteRender.of(state.lang), color = mutedColor(), fontSize = 11.sp)
            }
        }
    }
}

@Composable
fun StatusRow(state: AppState) {
    val title: String; val sub: String
    when (state.scanState) {
        ScanState.WAITING -> { title = Str.waitingTitle.of(state.lang); sub = Str.waitingDesc.of(state.lang) }
        ScanState.SELECTED, ScanState.ANALYZING -> { title = Str.analyzing.of(state.lang); sub = "" }
        ScanState.ANALYZED -> { title = Str.statusAnalyzed.of(state.lang); sub = "" }
        ScanState.RENDERING -> { title = Str.rendering.of(state.lang); sub = "" }
        ScanState.RENDERED -> { title = Str.statusRendered.of(state.lang); sub = "" }
        ScanState.EXPORTING -> { title = Str.exporting.of(state.lang); sub = "" }
        ScanState.FAILED -> { title = Str.statusFailed.of(state.lang); sub = state.errorMsg ?: "" }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(lineColor()), contentAlignment = Alignment.Center) {
            LineIcon(Ic.Wave, color = MaterialTheme.colorScheme.primary, size = 20.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (sub.isNotEmpty()) Text(sub, color = mutedColor(), fontSize = 11.sp)
        }
    }
}

@Composable
fun MetricRow(label: String, value: String, last: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, color = mutedColor(), fontSize = 11.sp)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 13.sp)
    }
    if (!last) HorizontalDivider(color = lineColor())
}

@Composable
fun ActionButtons(state: AppState) {
    when (state.scanState) {
        ScanState.ANALYZED -> PrimaryButton("${Str.btnProcess.of(state.lang)} · ${state.cost}◆") { state.removeAiDetection() }
        ScanState.RENDERED -> PrimaryButton(Str.btnExport.of(state.lang)) { state.requestExport() }
        ScanState.FAILED -> PrimaryButton(Str.btnProcess.of(state.lang)) { state.analyze() }
        else -> {}
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A5CFF))
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.5.sp) }
}

@Composable
fun BottomNav(lang: Lang, onHome: () -> Unit, onGift: () -> Unit, onSettings: () -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        NavigationBarItem(selected = false, onClick = onHome,
            icon = { LineIcon(Ic.Home, color = mutedColor(), size = 20.dp) },
            label = { Text(Str.navHome.of(lang), fontSize = 11.sp) })
        NavigationBarItem(selected = false, onClick = onGift,
            icon = { LineIcon(Ic.Gift, color = mutedColor(), size = 20.dp) },
            label = { Text(Str.navGift.of(lang), fontSize = 11.sp) })
        NavigationBarItem(selected = false, onClick = onSettings,
            icon = { LineIcon(Ic.Gear, color = mutedColor(), size = 20.dp) },
            label = { Text(Str.navSettings.of(lang), fontSize = 11.sp) })
    }
}

@Composable
fun ToastHost(state: AppState) {
    val msg = state.toast
    LaunchedEffect(msg) {
        if (msg != null) {
            kotlinx.coroutines.delay(2400)
            state.toast = null
        }
    }
    if (msg != null) {
        Box(Modifier.fillMaxSize().padding(bottom = 90.dp, start = 16.dp, end = 16.dp), contentAlignment = Alignment.BottomCenter) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFF6A5CFF)) {
                Text(
                    msg, color = Color.White, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.Bold,
                    fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    var b = bytes.toDouble(); var i = 0
    while (b >= 1024 && i < units.size - 1) { b /= 1024; i++ }
    return "%.1f %s".format(b, units[i])
}

fun formatInfoLine(state: AppState): String {
    if (state.info.isEmpty()) return Str.none.of(state.lang)
    return state.info.entries.joinToString(" · ") { "${it.key}: ${it.value}" }
}
