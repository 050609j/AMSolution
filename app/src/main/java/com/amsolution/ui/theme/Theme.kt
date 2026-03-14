package com.amsolution.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 앱 색상 팔레트
object AMColors {
    val TriggerColor = Color(0xFF1976D2)     // Blue
    val ConditionColor = Color(0xFF7B1FA2)   // Purple
    val ActionColor = Color(0xFF388E3C)      // Green
    val ErrorColor = Color(0xFFD32F2F)       // Red
    val WarningColor = Color(0xFFF57C00)     // Orange

    val Surface = Color(0xFF1E1E2E)
    val SurfaceVariant = Color(0xFF2A2A3E)
    val OnSurface = Color(0xFFE6E6FA)

    // 블록 타입별 배경
    val TriggerBg = Color(0xFF0D2137)
    val ConditionBg = Color(0xFF1A0D2E)
    val ActionBg = Color(0xFF0D1F0D)
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7EB3FF),
    onPrimary = Color(0xFF003064),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFCFBCFF),
    onSecondary = Color(0xFF38006B),
    secondaryContainer = Color(0xFF51008A),
    onSecondaryContainer = Color(0xFFEADDFF),
    tertiary = Color(0xFF99D99C),
    onTertiary = Color(0xFF003A02),
    tertiaryContainer = Color(0xFF005305),
    onTertiaryContainer = Color(0xFFB5F2B7),
    background = Color(0xFF1A1C2A),
    onBackground = Color(0xFFE3E2EE),
    surface = Color(0xFF1A1C2A),
    onSurface = Color(0xFFE3E2EE),
    surfaceVariant = Color(0xFF44464F),
    onSurfaceVariant = Color(0xFFC5C6D0),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A5CB4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E3FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF6750A4),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEADDFF),
    onSecondaryContainer = Color(0xFF21005D),
    tertiary = Color(0xFF006E1C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB5F2B7),
    onTertiaryContainer = Color(0xFF002204),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF1A1C2A),
    surface = Color.White,
    onSurface = Color(0xFF1A1C2A),
    error = Color(0xFFB00020),
    onError = Color.White,
)

@Composable
fun AMSolutionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = content
    )
}

// 블록 타입별 색상 반환
fun blockTypeColor(blockType: com.amsolution.data.models.BlockType): Color = when (blockType) {
    com.amsolution.data.models.BlockType.TRIGGER -> AMColors.TriggerColor
    com.amsolution.data.models.BlockType.CONDITION -> AMColors.ConditionColor
    com.amsolution.data.models.BlockType.ACTION -> AMColors.ActionColor
}
