package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

private val MiqatLightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftContainer,
    onPrimaryContainer = OnEmeraldSoft,
    secondary = BrassAntique,
    onSecondary = Color.White,
    secondaryContainer = BrassSoftContainer,
    onSecondaryContainer = OnBrassSoft,
    tertiary = EmeraldRich,
    onTertiary = Color.White,
    background = AlabasterBackground,
    onBackground = InkDark,
    surface = CardLight,
    onSurface = InkDark,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = DividerLight,
    outlineVariant = Color(0xFFE6E0D5),
    error = StatusError,
    onError = Color.White
)

private val MiqatDarkColorScheme = darkColorScheme(
    primary = JadeLuminous,
    onPrimary = OnJadeDark,
    primaryContainer = JadeContainerDark,
    onPrimaryContainer = OnJadeContainerDark,
    secondary = CrescentGold,
    onSecondary = OnGoldDark,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = EmeraldRich,
    onTertiary = ParchmentLight,
    background = NightBackground,
    onBackground = ParchmentLight,
    surface = NightSurface,
    onSurface = ParchmentLight,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = ParchmentMuted,
    outline = DividerDark,
    outlineVariant = Color(0xFF1A2F2B),
    error = StatusErrorDark,
    onError = Color(0xFF420A08)
)

private val MiqatShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MiqatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) MiqatDarkColorScheme else MiqatLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = MiqatShapes,
            content = content
        )
    }
}
