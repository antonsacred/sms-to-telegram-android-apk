package dev.smstotelegram.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    secondary = Color(0xFF0F766E),
    tertiary = Color(0xFF7C3AED),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF93B4FF),
    secondary = Color(0xFF5EEAD4),
    tertiary = Color(0xFFC4B5FD),
)

@Composable
fun SmsToTelegramTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}
