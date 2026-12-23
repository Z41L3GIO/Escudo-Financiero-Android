package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.example.R

// Exact Brand Palette extracted from web app assets/css/tailwind.built.css (commit ed81dbe)
val LegalGold = Color(0xFFD97706)          // rgb(217 119 6)  — bg-legal-gold / text-legal-gold
val LegalGoldHover = Color(0xFFB45309)     // rgb(180 83 9)   — hover:bg-legal-gold-hover
val LegalGoldBright = Color(0xFFF59E0B)    // amber-500
val LegalGoldBadgeText = Color(0xFFFCD34D) // amber-300
val ShieldGoldStroke = Color(0xFFC89B3C)   // SVG shield & .proc-card.is-active border
val LegalGoldAccent = Color(0xFFF3B73F)    // SVG shield cap & laurels
val LegalGoldSoft = Color(0xFFFEF3C7)      // amber-100

val LegalEmerald = Color(0xFF059669)       // rgb(5 150 105)  — text-legal-emerald
val LegalEmeraldBright = Color(0xFF10B981) // emerald-500
val AlertCrimson = Color(0xFFDC2626)       // red-600
val AlertRose = Color(0xFFE11D48)          // rose-600
val AlertRoseSoft = Color(0xFFFB7185)      // rose-400
val InfoIndigo = Color(0xFF4F46E5)         // indigo-600
val InfoIndigoBright = Color(0xFF6366F1)   // indigo-500
val SkyAccent = Color(0xFF0EA5E9)          // sky-500

val LegalNavy = Color(0xFF0B1329)          // rgb(11 19 41)   — bg-legal-navy
val ShieldNavy = Color(0xFF091428)         // SVG shield inner navy
val ObsidianBase = Color(0xFF090D16)       // rgb(9 13 22)    — dark:bg-obsidian-base
val ObsidianSurface = Color(0xFF111827)    // rgb(17 24 39)   — dark:bg-obsidian-surface
val ObsidianElevated = Color(0xFF1A2234)   // rgb(26 34 52)   — dark:bg-obsidian-elevated
val ObsidianBorder = Color(0xFF1F293D)     // rgb(31 41 61)   — dark:border-obsidian-border
val ObsidianBorderLight = Color(0xFF2B364D)// rgb(43 54 77)   — dark:border-obsidian-borderLight

val LegalPaper = Color(0xFFF8FAFC)         // rgb(248 250 252)— bg-legal-paper
val PureWhite = Color(0xFFFFFFFF)
val SlateInk = Color(0xFF0F172A)           // slate-900
val SlateMuted = Color(0xFF475569)         // slate-600
val SlateSubtle = Color(0xFF64748B)        // slate-500
val SlateBorder = Color(0xFFE2E8F0)        // slate-200
val SlateHover = Color(0xFFF1F5F9)         // slate-100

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
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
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
    surfaceVariant = SlateHover,
    onSurfaceVariant = SlateMuted,
    outline = SlateBorder
)

private val HighContrastLightColors = LightColors.copy(
    background = PureWhite,
    onBackground = Color.Black,
    surface = PureWhite,
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF1E293B),
    outline = Color(0xFF334155)
)

private val DarkColors = darkColorScheme(
    primary = LegalGold,
    onPrimary = PureWhite,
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
    error = AlertRoseSoft,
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

private val HighContrastDarkColors = DarkColors.copy(
    background = Color.Black,
    onBackground = PureWhite,
    surface = Color(0xFF0A0F1A),
    onSurface = PureWhite,
    surfaceVariant = Color(0xFF182235),
    onSurfaceVariant = Color(0xFFE2E8F0),
    outline = Color(0xFF64748B)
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
    fontScaleMultiplier: Float = 1.0f,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = darkThemeOverride ?: isSystemInDarkTheme()
    val scheme = when {
        useDark && highContrast -> HighContrastDarkColors
        useDark -> DarkColors
        highContrast -> HighContrastLightColors
        else -> LightColors
    }
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = (currentDensity.fontScale * fontScaleMultiplier).coerceIn(0.85f, 1.35f)
    )
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = scheme,
            typography = EscudoTypography,
            content = content
        )
    }
}
