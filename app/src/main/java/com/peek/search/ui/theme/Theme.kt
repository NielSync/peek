package com.peek.search.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.peek.search.data.ThemeMode

private val Green = Color(0xFF006D41)
private val GreenDark = Color(0xFF5BD997)
private val GreenContainer = Color(0xFF93F5BE)
private val OnGreenContainer = Color(0xFF00391E)

private val LightColors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = OnGreenContainer,
    secondary = Color(0xFF4C6357),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0E8DC),
    onSecondaryContainer = Color(0xFF0A2018),
    tertiary = Color(0xFF3C6472),
    onTertiary = Color.White,
    background = Color(0xFFF7FBF4),
    onBackground = Color(0xFF171D19),
    surface = Color(0xFFF7FBF4),
    onSurface = Color(0xFF171D19),
    surfaceContainer = Color(0xFFEDF2EC),
    surfaceContainerHigh = Color(0xFFE7EDE6),
)

private val DarkColors = darkColorScheme(
    primary = GreenDark,
    onPrimary = Color(0xFF00391E),
    primaryContainer = Color(0xFF005230),
    onPrimaryContainer = GreenContainer,
    secondary = Color(0xFFB1CCC0),
    onSecondary = Color(0xFF1D352B),
    secondaryContainer = Color(0xFF344C41),
    onSecondaryContainer = Color(0xFFCDE8DB),
    tertiary = Color(0xFFA4CDDC),
    onTertiary = Color(0xFF043541),
    background = Color(0xFF0E1511),
    onBackground = Color(0xFFDDE4DC),
    surface = Color(0xFF0E1511),
    onSurface = Color(0xFFDDE4DC),
    surfaceContainer = Color(0xFF1A201C),
    surfaceContainerHigh = Color(0xFF252B26),
)

@Composable
fun PeekTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(LocalContext.current)
            else dynamicLightColorScheme(LocalContext.current)
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
