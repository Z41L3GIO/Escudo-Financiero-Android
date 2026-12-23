package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Brand Palette — Executive Obsidian & Legal Gold
val LegalGold = Color(0xFFC89B3C)
val LegalGoldBright = Color(0xFFD4A843)
val LegalGoldSoft = Color(0xFFFEF3C7)
val LegalEmerald = Color(0xFF059669)
val LegalEmeraldBright = Color(0xFF10B981)
val AlertCrimson = Color(0xFFDC2626)
val AlertRose = Color(0xFFFB7185)
val InfoIndigo = Color(0xFF4F46E5)

val ObsidianBase = Color(0xFF090D16)
val ObsidianSurface = Color(0xFF111827)
val ObsidianElevated = Color(0xFF162033)
val ObsidianBorder = Color(0xFF24324D)

val LegalPaper = Color(0xFFF6F7FA)
val PureWhite = Color(0xFFFFFFFF)
val SlateInk = Color(0xFF0F172A)
val SlateMuted = Color(0xFF475569)
val SlateBorder = Color(0xFFE2E8F0)

val NewsreaderFont = FontFamily(
    Font(R.font.newsreader, FontWeight.Normal),
    Font(R.font.newsreader, FontWeight.SemiBold),
    Font(R.font.newsreader, FontWeight.Bold)
)

val InterFont = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold)
)

val JetBrainsMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

private val LightColors = lightColorScheme(
    primary = SlateInk,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE9EFF8),
    onPrimaryContainer = SlateInk,
    secondary = LegalGold,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFFEF5E0),
    onSecondaryContainer = Color(0xFF5C420E),
    tertiary = LegalEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = AlertCrimson,
    onError = PureWhite,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = LegalPaper,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFEEF2F7),
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder
)

private val DarkColors = darkColorScheme(
    primary = LegalGoldBright,
    onPrimary = ObsidianBase,
    primaryContainer = Color(0xFF26334D),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = LegalEmeraldBright,
    onSecondary = ObsidianBase,
    secondaryContainer = Color(0xFF0D332B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFF818CF8),
    onTertiary = ObsidianBase,
    tertiaryContainer = Color(0xFF1E224A),
    onTertiaryContainer = Color(0xFFC7D2FE),
    error = AlertRose,
    onError = Color(0xFF4C0519),
    errorContainer = Color(0xFF45121B),
    onErrorContainer = Color(0xFFFECDD3),
    background = ObsidianBase,
    onBackground = Color(0xFFF1F5F9),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = ObsidianBorder
)

val EscudoTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NewsreaderFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NewsreaderFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = NewsreaderFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = NewsreaderFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = InterFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun EscudoTheme(
    darkThemeOverride: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDark = darkThemeOverride ?: isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = EscudoTypography,
        content = content
    )
}
