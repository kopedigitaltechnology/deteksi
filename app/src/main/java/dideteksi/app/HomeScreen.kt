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
    var showGuide by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()

    // Kalau pengguna pindah ke tema Terang lewat Pengaturan, ikon status/navigation bar
    // ikut disesuaikan (gelap di atas terang), supaya tidak ada yang tidak terbaca.
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Waves()
        AppTheme(dark = true) {
            Scaffold(containerColor = Color.Transparent, contentColor = Color.White,
                bottomBar = { BottomNav(state.lang, { showSettings = false; showReward = false }, { showSettings = true }) }
            ) { padding ->
                Column(Modifier.padding(padding).fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    HomeHeader(state) { showReward = true }
                    if (state.uri == null) InputCard(state) { showGuide = true } else { MediaCard(state); ScanCard(state) }
                    Features()
                    if (state.uri == null) InfoCard { showPrivacy = true }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (showGuide) GuideDialog { showGuide = false }
        ProcessingOverlay(visible = state.overlayVisible, progress = state.overlayProgress, label = state.overlayLabel)
        ToastHost(state)
        if (state.needDiamond) NeedDiamond(state)
        if (showSettings) SettingsSheet(state, onDismiss = { showSettings = false }, onOpenPrivacy = { showSettings = false; showPrivacy = true })
        if (showReward) RewardSheet(state, onDismiss = { showReward = false })
        if (showPrivacy) PrivacySheet(state, onDismiss = { showPrivacy = false })
        if (state.onboarding) Onboarding { state.finishOnboarding() }
        if (state.showAbuseWarning) AbuseWarningDialog(onConfirm = { state.confirmAbuseWarning(it) })
    }
}

@Composable
fun MediaCard(state: AppState) {
    val u = state.uri ?: return
    Reveal(0, Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xFF0C0830)).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                if (state.mime.startsWith("image/")) AsyncImage(model = u, contentDescription = null,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp), contentScale = ContentScale.Fit)
                else VideoPlayer(u)
            }
            Text(state.fileName + "  (" + formatSize(state.fileSize) + ")", fontSize = 12.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 10.dp))
            NeonButton("Pilih media lain") { state.pickMedia() }
        }
    }
}

@Composable
fun ScanCard(state: AppState) {
    Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            StatusRow(state)
            val done = state.scanState == ScanState.ANALYZED || state.scanState == ScanState.RENDERED
            if (done && state.origin.keys.all { it in Engines.ALWAYS_ON }) Text("Tidak ada jejak yang ditemukan pada file ini.", fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 12.dp))
            state.origin.entries.forEachIndexed { i, e -> key(state.uri, e.key) { Reveal(i * 40, Modifier.fillMaxWidth()) { Column { MetricRow(e.key, e.value) } } } }
            Spacer(Modifier.height(12.dp))
            ActionButtons(state)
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
        ScanState.ANALYZED -> PrimaryButton("${Str.btnProcess.of(state.lang)} · ${state.cost}◆") { state.tapRemoveAiDetection() }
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
fun ToastHost(state: AppState) {
    val msg = state.toast
    LaunchedEffect(msg) {
        if (msg != null) {
            kotlinx.coroutines.delay(2400)
            state.toast = null
        }
    }
    if (msg != null) {
        androidx.compose.ui.window.Popup(popupPositionProvider = TopCenterPos) {
            Surface(Modifier.padding(horizontal = 16.dp), shape = RoundedCornerShape(16.dp), color = Color(0xFF6A5CFF)) {
                Text(msg, color = Color.White, modifier = Modifier.padding(14.dp), fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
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
