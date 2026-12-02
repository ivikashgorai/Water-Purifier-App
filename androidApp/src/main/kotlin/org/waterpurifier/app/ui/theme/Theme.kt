package org.waterpurifier.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalIsDarkTheme = compositionLocalOf { false }

private val LightColors = lightColorScheme(
    primary = Color(0xFF0F2942),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFECFEFF),
    onPrimaryContainer = Color(0xFF0E7490),
    secondary = Color(0xFF0E7490),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0F2942),
    tertiary = Color(0xFF164E63),
    background = Color(0xFFF6F8FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEFF3F7),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE5EAF0),
    outlineVariant = Color(0xFFE5EAF0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF13313B),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF16324A),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF0E7490),
    background = Color(0xFF0B1117),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF151D26),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2936),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF24303D),
    outlineVariant = Color(0xFF24303D),
    error = Color(0xFFEF4444),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3B1519),
    onErrorContainer = Color(0xFFFCA5A5)
)

@Composable
fun AquaPureTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
