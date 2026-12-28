@file:OptIn(ExperimentalMaterial3Api::class)

package dideteksi.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SheetHeader(title: String, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontWeight = FontWeight.Black, fontSize = 17.sp)
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(lineColor()).clickable(onClick = onClose),
            contentAlignment = Alignment.Center
        ) { LineIcon(Ic.Close, color = MaterialTheme.colorScheme.onSurface, size = 13.dp) }
    }
}

@Composable
fun OutlinedSmallButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun SettingRowInline(title: String, subtitle: String, buttonText: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = mutedColor(), fontSize = 11.sp, maxLines = 2)
            }
            OutlinedSmallButton(buttonText, enabled, onClick)
        }
        HorizontalDivider(color = lineColor())
    }
}

@Composable
fun SettingRowBlock(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(subtitle, color = mutedColor(), fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            content()
        }
        HorizontalDivider(color = lineColor())
    }
}

@Composable
fun <T> SegButtons(options: List<Pair<String, T>>, current: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            val active = value == current
            Surface(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable { onSelect(value) },
                shape = RoundedCornerShape(14.dp),
                color = if (active) Indigo.copy(alpha = .22f) else lineColor(),
                border = if (active) BorderStroke(1.5.dp, Indigo) else null
            ) {
                Text(
                    label, modifier = Modifier.padding(vertical = 12.dp).fillMaxWidth(), textAlign = TextAlign.Center,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = LocalContentColor.current
                )
            }
        }
    }
}

@Composable
fun SettingsSheet(state: AppState, onDismiss: () -> Unit, onOpenPrivacy: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(20.dp).padding(bottom = 28.dp)) {
            SheetHeader(Str.settingsTitle.of(state.lang), onDismiss)
            SettingRowBlock(Str.langLabel.of(state.lang), Str.langSub.of(state.lang)) {
                SegButtons(listOf("Indonesia" to Lang.ID, "English" to Lang.EN), state.lang) { state.lang = it }
            }
            SettingRowBlock(Str.themeLabel.of(state.lang), Str.themeSub.of(state.lang)) {
                SegButtons(
                    listOf(Str.themeDark.of(state.lang) to true, Str.themeLight.of(state.lang) to false),
                    state.dark
                ) { state.dark = it }
            }
            SettingRowInline(Str.versionLabel.of(state.lang), state.versionText,
                if (state.checkingUpdate) Str.checking.of(state.lang) else Str.checkUpdateBtn.of(state.lang),
                enabled = !state.checkingUpdate) { state.checkUpdate() }
            SettingRowInline(Str.devLabel.of(state.lang), Str.devSub.of(state.lang), Str.websiteBtn.of(state.lang)) { state.openWebsite() }
            SettingRowInline(Str.privacyLabel.of(state.lang), Str.privacySub.of(state.lang), Str.viewBtn.of(state.lang)) { onOpenPrivacy() }
        }
    }
}

@Composable
fun RewardTableRow(label: String, value: String, last: Boolean = false) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = mutedColor())
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (!last) HorizontalDivider(color = lineColor())
    }
}

@Composable
fun RewardSheet(state: AppState, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var loadingAd by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.padding(20.dp).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SheetHeader(Str.rewardTitle.of(state.lang), onDismiss)
            ToastHost(state)
            if (!state.rewardInfo.canWatch) Text(LIMIT_MSG, color = Cyan, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(Indigo.copy(alpha = .18f)),
                contentAlignment = Alignment.Center
            ) { LineIcon(Ic.Gift, color = Color(0xFF8B7DFF), size = 32.dp) }
            Spacer(Modifier.height(14.dp))
            Text(Str.rewardHeading.of(state.lang), fontWeight = FontWeight.Black, fontSize = 17.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text(Str.rewardDesc.of(state.lang), color = mutedColor(), fontSize = 12.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(lineColor().copy(alpha = .4f))
                    .padding(horizontal = 14.dp)
            ) {
                RewardTableRow(Str.rewardRow1.of(state.lang), Str.rewardRow1v.of(state.lang))
                RewardTableRow(Str.rewardRow2.of(state.lang), Str.rewardRow2v.of(state.lang))
                RewardTableRow(Str.rewardRow3.of(state.lang), Str.rewardRow3v.of(state.lang), last = true)
            }
            Spacer(Modifier.height(16.dp))
            val info = state.rewardInfo
            Text("${Str.todayProgress.of(state.lang)}: ${info.todayCount}/${info.maxPerDay}", color = mutedColor(), fontSize = 11.sp)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { loadingAd = true; state.watchAd { loadingAd = false } },
                enabled = info.canWatch && !loadingAd,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, disabledContainerColor = lineColor())
            ) {
                Text(
                    if (!info.canWatch) Str.dailyLimitBtn.of(state.lang) else if (loadingAd) "…" else Str.watchAdBtn.of(state.lang),
                    fontWeight = FontWeight.Black, fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(Str.rewardFootnote.of(state.lang), color = mutedColor(), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PrivacyBlock(title: String, desc: String) {
    Column(Modifier.padding(vertical = 10.dp)) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Spacer(Modifier.height(4.dp))
        Text(desc, color = mutedColor(), fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
fun PrivacySheet(state: AppState, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(20.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            SheetHeader(Str.privacyTitle.of(state.lang), onDismiss)
            PrivacyBlock(Str.privacy1.of(state.lang), Str.privacy1Desc.of(state.lang))
            PrivacyBlock(Str.privacy2.of(state.lang), Str.privacy2Desc.of(state.lang))
            PrivacyBlock(Str.privacy3.of(state.lang), Str.privacy3Desc.of(state.lang))
        }
    }
}
