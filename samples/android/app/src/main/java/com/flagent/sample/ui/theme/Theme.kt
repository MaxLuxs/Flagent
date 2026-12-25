package com.flagent.sample.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object SamplePalette {
    val Canvas = Color(0xFF0B1220)
    val Panel = Color(0xFF121A2B)
    val Raised = Color(0xFF172033)
    val Hairline = Color(0x14FFFFFF)
    val HairlineStrong = Color(0x24FFFFFF)
    val Text = Color(0xFFF8FAFC)
    val Muted = Color(0xFF94A3B8)
    val Faint = Color(0xFF64748B)
    val Primary = Color(0xFF0EA5E9)
    val PrimarySoft = Color(0x330EA5E9)
    val Success = Color(0xFF10B981)
    val SuccessSoft = Color(0x3310B981)
}

private val ConsoleScheme = darkColorScheme(
    primary = SamplePalette.Primary,
    onPrimary = Color.White,
    primaryContainer = SamplePalette.PrimarySoft,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF14B8A6),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0x3314B8A6),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF1C1404),
    tertiaryContainer = Color(0x33F59E0B),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = Color(0xFFEF4444),
    onError = Color.White,
    errorContainer = Color(0x33EF4444),
    onErrorContainer = Color(0xFFFECACA),
    background = SamplePalette.Canvas,
    onBackground = SamplePalette.Text,
    surface = SamplePalette.Panel,
    onSurface = SamplePalette.Text,
    surfaceVariant = SamplePalette.Raised,
    onSurfaceVariant = SamplePalette.Muted,
    outline = SamplePalette.HairlineStrong,
    outlineVariant = SamplePalette.Hairline,
)

private val ConsoleTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 28.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 11.sp, letterSpacing = 0.8.sp),
)

@Composable
fun FlagentTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ConsoleScheme,
        typography = ConsoleTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp),
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(12.dp),
            large = RoundedCornerShape(16.dp),
        ),
        content = content
    )
}
