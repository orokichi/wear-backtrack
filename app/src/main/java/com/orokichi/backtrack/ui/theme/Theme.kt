package com.orokichi.backtrack.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.dynamicColorScheme

/**
 * Wear Material 3 Expressive theme.
 *
 * [dynamicColorScheme] follows the watch face / device color settings. It returns null when
 * dynamic color is unavailable (for example on a device without a matching watch face), so a
 * calm outdoor palette is used as the fallback.
 */
@Composable
fun BacktrackTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val dynamic = remember(context) {
        runCatching { dynamicColorScheme(context) }.getOrNull()
    }
    MaterialTheme(
        colorScheme = dynamic ?: FallbackColorScheme,
        content = content,
    )
}

private val FallbackColorScheme: ColorScheme = ColorScheme().copy(
    primary = Color(0xFF9BD7B4),
    primaryDim = Color(0xFF6FAF8E),
    primaryContainer = Color(0xFF1F4636),
    onPrimary = Color(0xFF062318),
    onPrimaryContainer = Color(0xFFB9F0D0),
    secondary = Color(0xFFFFD08A),
    secondaryDim = Color(0xFFD9A65C),
    secondaryContainer = Color(0xFF4A3A19),
    onSecondary = Color(0xFF2A1D00),
    onSecondaryContainer = Color(0xFFFFE6BC),
    tertiary = Color(0xFF9EC6FF),
    tertiaryDim = Color(0xFF6E9BD1),
    tertiaryContainer = Color(0xFF1B3550),
    onTertiary = Color(0xFF001B33),
    onTertiaryContainer = Color(0xFFD3E4FF),
)
