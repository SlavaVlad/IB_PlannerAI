package com.npu.ibojevplanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF386653), onPrimary = Color.White,
    primaryContainer = Color(0xFFD0EBDD), onPrimaryContainer = Color(0xFF173B2D),
    secondary = Color(0xFF5C665C), secondaryContainer = Color(0xFFE0E8DC),
    background = Color(0xFFF8F9F4), surface = Color(0xFFF8F9F4),
    surfaceContainerLow = Color(0xFFF0F3EB), surfaceContainerHigh = Color(0xFFE7EDE2),
    onSurface = Color(0xFF202820), onSurfaceVariant = Color(0xFF505C50)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA2D1B9), primaryContainer = Color(0xFF254F3D),
    secondaryContainer = Color(0xFF354A3F), background = Color(0xFF111813),
    surface = Color(0xFF111813), surfaceContainerLow = Color(0xFF19231C),
    surfaceContainerHigh = Color(0xFF263229)
)

@Composable
fun IBOJevPlannerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) DarkColors else LightColors, typography = Typography, content = content)
}
