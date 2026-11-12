package com.pankqx.gallery.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Dark = darkColorScheme(
    primary = Color(0xFFA9B8FF),
    onPrimary = Color(0xFF14204F),
    primaryContainer = Color(0xFF2C3870),
    secondary = Color(0xFFFFB59C),
    tertiary = Color(0xFFC5B5FF),
    background = Color(0xFF0E0F13),
    surface = Color(0xFF0E0F13),
    surfaceVariant = Color(0xFF22242C),
    surfaceContainer = Color(0xFF17181E),
    surfaceContainerHigh = Color(0xFF1E2027),
    surfaceContainerHighest = Color(0xFF272932),
)

private val Light = lightColorScheme(
    primary = Color(0xFF3F55C4),
    primaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFFB5502F),
    tertiary = Color(0xFF6A55C9),
    background = Color(0xFFF7F7FA),
    surface = Color(0xFFF7F7FA),
    surfaceVariant = Color(0xFFE4E5EC),
    surfaceContainer = Color(0xFFEEEFF4),
    surfaceContainerHigh = Color(0xFFE8E9EF),
    surfaceContainerHighest = Color(0xFFE2E3EA),
)

@Composable
fun GalleryTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
