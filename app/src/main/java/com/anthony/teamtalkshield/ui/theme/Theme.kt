package com.anthony.teamtalkshield.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.anthony.teamtalkshield.model.LinkState

val ShieldGreen = Color(0xFF3DDC84)
val ShieldAmber = Color(0xFFFFB020)
val ShieldRed = Color(0xFFFF5C5C)
val ShieldGrey = Color(0xFF8A97A3)
val ShieldOrange = Color(0xFFFF9F45)
val ShieldBlue = Color(0xFF7CC4FF)

val DarkBackground = Color(0xFF0B1015)
val DarkSurface = Color(0xFF141B22)
val DarkSurfaceHigh = Color(0xFF1C252E)
val DarkOutline = Color(0xFF2A3540)
val LightText = Color(0xFFE6EDF3)

private val ShieldColors = darkColorScheme(
    primary = ShieldBlue,
    onPrimary = Color(0xFF04222F),
    primaryContainer = Color(0xFF143447),
    onPrimaryContainer = LightText,
    secondary = ShieldGreen,
    onSecondary = Color(0xFF04220F),
    background = DarkBackground,
    onBackground = LightText,
    surface = DarkSurface,
    onSurface = LightText,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = Color(0xFFB6C2CC),
    outline = DarkOutline,
    error = ShieldRed,
    onError = Color(0xFF2A0000)
)

private val ShieldTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    labelLarge = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 14.sp, lineHeight = 18.sp)
)

fun statusColor(status: LinkState): Color = when (status) {
    LinkState.CONNECTED -> ShieldGreen
    LinkState.CONNECTING -> ShieldAmber
    LinkState.ERROR -> ShieldRed
    LinkState.DISCONNECTED -> ShieldGrey
}

@Composable
fun TeamTalkShieldTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Always dark. Anthony asked for a dark theme by default.
    MaterialTheme(
        colorScheme = ShieldColors,
        typography = ShieldTypography,
        content = content
    )
}
