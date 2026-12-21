package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Exact Citra Abadi Racing POS palette from HTML :root
val RacingOrange = Color(0xFFFF6B00)
val RacingOrangeLight = Color(0xFFFF8C1A)
val RacingOrangeDark = Color(0xFFE05500)
val RacingCyan = Color(0xFF00E5FF)
val RacingCyanDark = Color(0xFF00B8D4)
val RacingGreen = Color(0xFF00E676)
val RacingGreenDark = Color(0xFF00C853)
val RacingRed = Color(0xFFFF3D5A)
val RacingAmber = Color(0xFFFFB020)
val RacingBlue = Color(0xFF4D9FFF)
val RacingMagenta = Color(0xFFFF2D95)
val RacingAcid = Color(0xFFA8FF3E)
val RacingViolet = Color(0xFF9B6BFF)

val RacingBg = Color(0xFF0A0E17)
val RacingBg2 = Color(0xFF0F1420)
val RacingCard = Color(0xFF141A28)
val RacingCard2 = Color(0xFF1A2133)
val RacingOverlay = Color(0xFF1E2740)
val RacingText = Color(0xFFE8ECF4)
val RacingMuted = Color(0xFF8B95A8)
val RacingBorder = Color(0xFF2A3348)
val RacingScrim = Color(0xD104070E)

val WhatsAppGreen = Color(0xFF25D366)
val WhatsAppDark = Color(0xFF128C7E)
val WhatsAppBubbleBg = Color(0xFF0B3D2C)
val WhatsAppBubbleText = Color(0xFFDCF8C6)

val ChartHues = listOf(
    RacingOrange,
    RacingCyan,
    RacingGreen,
    RacingAmber,
    RacingMagenta,
    RacingBlue,
    RacingAcid,
    RacingViolet
)

fun categoryColor(cat: String): Color = when (cat) {
    "Ban" -> RacingOrange
    "Oli" -> RacingCyanDark
    "Rem" -> RacingRed
    "Kelistrikan" -> RacingAmber
    "Drivetrain" -> RacingAcid
    "Aksesoris" -> RacingMagenta
    "Sembako" -> RacingViolet
    else -> RacingBlue
}
