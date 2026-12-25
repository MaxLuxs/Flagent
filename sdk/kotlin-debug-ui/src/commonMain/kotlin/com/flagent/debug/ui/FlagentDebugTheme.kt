package com.flagent.debug.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object FlagentConsole {
    val Canvas = Color(0xFF0B1220)
    val Sidebar = Color(0xFF0E1726)
    val Panel = Color(0xFF121A2B)
    val PanelRaised = Color(0xFF172033)
    val Hairline = Color(0x14FFFFFF)
    val HairlineStrong = Color(0x24FFFFFF)
    val Text = Color(0xFFF8FAFC)
    val TextMuted = Color(0xFF94A3B8)
    val TextFaint = Color(0xFF64748B)
    val Primary = Color(0xFF0EA5E9)
    val PrimarySoft = Color(0x330EA5E9)
    val Teal = Color(0xFF14B8A6)
    val Success = Color(0xFF10B981)
    val SuccessSoft = Color(0x3310B981)
    val Danger = Color(0xFFEF4444)
    val DangerSoft = Color(0x33EF4444)
    val Warning = Color(0xFFF59E0B)
    val CodeBg = Color(0xFF0A101C)
    val CodeText = Color(0xFFCBD5E1)
    val Mono = FontFamily.Monospace
}

private val ConsoleScheme = darkColorScheme(
    primary = FlagentConsole.Primary,
    onPrimary = Color.White,
    primaryContainer = FlagentConsole.PrimarySoft,
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = FlagentConsole.Teal,
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0x3314B8A6),
    onSecondaryContainer = Color(0xFF99F6E4),
    error = FlagentConsole.Danger,
    onError = Color.White,
    errorContainer = FlagentConsole.DangerSoft,
    onErrorContainer = Color(0xFFFECACA),
    background = FlagentConsole.Canvas,
    onBackground = FlagentConsole.Text,
    surface = FlagentConsole.Panel,
    onSurface = FlagentConsole.Text,
    surfaceVariant = FlagentConsole.PanelRaised,
    onSurfaceVariant = FlagentConsole.TextMuted,
    outline = FlagentConsole.HairlineStrong,
    outlineVariant = FlagentConsole.Hairline,
)

private val ConsoleTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        letterSpacing = (-0.4).sp,
        color = FlagentConsole.Text,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = FlagentConsole.TextMuted,
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
    ),
)

private val ConsoleShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
internal fun FlagentDebugTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ConsoleScheme,
        typography = ConsoleTypography,
        shapes = ConsoleShapes,
        content = content
    )
}
