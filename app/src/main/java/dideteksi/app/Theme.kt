package dideteksi.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

val Indigo = Color(0xFF6A5CFF)
val Cyan = Color(0xFF12B8D6)

private val BgDark = Color(0xFF07051F)
private val SurfaceDark = Color(0xFF140F3A)
private val LineDark = Color(0xFF2E2670)
private val TextDark = Color(0xFFEEF2FF)
private val MutedDark = Color(0xFF98A4C2)

private val BgLight = Color(0xFFEEF1F8)
private val SurfaceLight = Color(0xFFFFFFFF)
private val LineLight = Color(0xFFDFE4F0)
private val TextLight = Color(0xFF141B2E)
private val MutedLight = Color(0xFF66728C)

private val DarkColors = darkColorScheme(
    primary = Indigo, secondary = Cyan, background = BgDark, surface = SurfaceDark,
    onPrimary = Color.White, onBackground = TextDark, onSurface = TextDark,
    outline = LineDark, error = Color(0xFFFF6B6B)
)
private val LightColors = lightColorScheme(
    primary = Indigo, secondary = Cyan, background = BgLight, surface = SurfaceLight,
    onPrimary = Color.White, onBackground = TextLight, onSurface = TextLight,
    outline = LineLight, error = Color(0xFFD64545)
)

val LocalAppDark = compositionLocalOf { true }

@Composable
fun AppTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppDark provides dark) {
        MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
    }
}

@Composable fun mutedColor(): Color = if (LocalAppDark.current) MutedDark else MutedLight
@Composable fun lineColor(): Color = if (LocalAppDark.current) LineDark else LineLight
