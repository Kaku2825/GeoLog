package com.geolog.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object GeoColors {
    val Canvas = Color(0xFFF4F5F7)
    val Surface = Color(0xFFFFFFFF)
    val Border = Color(0xFFE0E3E9)
    val Ink = Color(0xFF111318)
    val InkMuted = Color(0xFF5D6573)
    val Accent = Color(0xFFE8451E)
    val AccentSoft = Color(0xFFFDF0EC)
    val DarkBar = Color(0xFF111318)
    val DarkSurface = Color(0xFF1C2028)
    val Success = Color(0xFF1B8A5A)

    val OptionPaletteHex = listOf(
        "#111318", // Charcoal
        "#E8451E", // Vermilion
        "#2563EB", // Cobalt
        "#16A34A", // Emerald
        "#D97706", // Amber
        "#7C3AED", // Violet
        "#0891B2", // Cyan
        "#64748B"  // Slate
    )

    fun parseHexColor(hex: String?, fallback: Color = Ink): Color {
        if (hex.isNullOrBlank()) return fallback
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (_: Exception) {
            fallback
        }
    }
}

private val LightColors = lightColorScheme(
    primary = GeoColors.Accent,
    onPrimary = Color.White,
    secondary = GeoColors.Ink,
    onSecondary = Color.White,
    background = GeoColors.Canvas,
    onBackground = GeoColors.Ink,
    surface = GeoColors.Surface,
    onSurface = GeoColors.Ink,
    surfaceVariant = GeoColors.Canvas,
    onSurfaceVariant = GeoColors.InkMuted,
    outline = GeoColors.Border
)

val MonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum"
)

private val FieldTypography = Typography(
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = GeoColors.Ink
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        color = GeoColors.Ink
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun GeoLogTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = FieldTypography,
        content = content
    )
}
