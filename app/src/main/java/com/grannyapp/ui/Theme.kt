package com.grannyapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Tile colours, all dark enough for white text to be easy to read. */
object Tiles {
    val Bus = Color(0xFFB71C1C)
    val WhatsOn = Color(0xFF5E2B97)
    val Family = Color(0xFF1B5E20)
    val Walks = Color(0xFF00574B)
    val Photos = Color(0xFF9C1450)
    val Blue = Color(0xFF1356A8)
}

private val colors = lightColorScheme(
    primary = Tiles.Blue,
    onPrimary = Color.White,
    background = Color(0xFFFFFDF7),
    onBackground = Color(0xFF111111),
    surface = Color.White,
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFF2EEE3),
    onSurfaceVariant = Color(0xFF1E1E1E),
    error = Color(0xFFB00020),
)

private val base = Typography()
private val type = base.copy(
    displaySmall = base.displaySmall.copy(fontSize = 38.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(fontSize = 22.sp, lineHeight = 30.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 19.sp, lineHeight = 26.sp),
    labelLarge = base.labelLarge.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
)

@Composable
fun GrannyTheme(content: @Composable () -> Unit) {
    // Always the light, high-contrast look, whatever the phone's dark mode says.
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
