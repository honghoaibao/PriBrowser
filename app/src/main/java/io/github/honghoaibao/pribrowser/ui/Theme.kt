package io.github.honghoaibao.pribrowser.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The accent used for the logo, the main action and the loading bar. */
val BrandGradient = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF0EA5A4)))
val PrivateGradient = Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF3B2A63)))

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E5FF),
    onPrimaryContainer = Color(0xFF221C7A),
    secondary = Color(0xFF0D8F8E),
    secondaryContainer = Color(0xFFD5F5F1),
    onSecondaryContainer = Color(0xFF07403F),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF161826),
    surface = Color(0xFFF6F7FB),
    onSurface = Color(0xFF161826),
    onSurfaceVariant = Color(0xFF585C72),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF0F1F8),
    surfaceContainerHighest = Color(0xFFEAECF5),
    outline = Color(0xFFB9BDD0),
    outlineVariant = Color(0xFFE0E2EE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5A1FF),
    onPrimary = Color(0xFF17134D),
    primaryContainer = Color(0xFF2E2A78),
    onPrimaryContainer = Color(0xFFE3E1FF),
    secondary = Color(0xFF4FD8C4),
    secondaryContainer = Color(0xFF114A47),
    onSecondaryContainer = Color(0xFFC8F4EC),
    background = Color(0xFF0B0D17),
    onBackground = Color(0xFFE8E9F3),
    surface = Color(0xFF0B0D17),
    onSurface = Color(0xFFE8E9F3),
    onSurfaceVariant = Color(0xFFA6AAC0),
    surfaceContainerLowest = Color(0xFF080A12),
    surfaceContainerLow = Color(0xFF121524),
    surfaceContainer = Color(0xFF151929),
    surfaceContainerHigh = Color(0xFF1B2033),
    surfaceContainerHighest = Color(0xFF22273D),
    outline = Color(0xFF464C68),
    outlineVariant = Color(0xFF262B42),
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun PriBrowserTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = AppShapes,
        content = content,
    )
}
