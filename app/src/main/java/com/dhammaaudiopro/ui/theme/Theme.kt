package com.dhammaaudiopro.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Clean 3D Clay Sanctuary Palette (Porcelain White, Pure Black Text Ink, Emerald Teal, Ocean Blue, Warm Orange - Zero Purple, Zero Black UI)
val DeepTealPrimary = Color(0xFF0D9488)       // Vivid Sacred Teal #0D9488
val ForestGreenDeep = Color(0xFF2563EB)       // Sanctuary Ocean Blue #2563EB
val EmeraldAccent = Color(0xFF14B8A6)         // Luminous Teal #14B8A6
val SageMintAccent = Color(0xFF2DD4BF)        // Soft Mint Accent #2DD4BF
val CreamParchment = Color(0xFFF3F6FA)        // Cloud Porcelain #F3F6FA

// Warm Orange & Ocean Teal-Blue Accent Surfaces (Zero Purple, Zero Black)
val ClayPinkAccent = Color(0xFFF97316)        // Warm Sanctuary Orange #F97316
val ClayOrangeAccent = Color(0xFFFB923C)      // Luminous Gold-Orange #FB923C
val ClayMidnightSurface = Color(0xFF1D4E5F)   // Rich Ocean Teal-Blue Surface
val ClayMidnightTop = Color(0xFF28697E)       // Ocean Teal-Blue Top Cap
val ClayMidnightLip = Color(0xFF133A47)       // Ocean Teal-Blue Extruded Lip

// Light Mode Porcelain Floating Dock / Search Tokens
val LightDockTop = Color(0xFFFFFFFF)
val LightDockSurface = Color(0xFFF0F4F8)
val LightDockLip = Color(0xFFC8D5E0)
val LightDockBorder = Color(0x330D9488)

val CoolWhiteBg = Color(0xFFF3F6FA)
val MistSurfaceLow = Color(0xFFEDF2F7)
val MistSurface = Color(0xFFE3EAF2)
val MistSurfaceHigh = Color(0xFFD5E0EC)
val CardCoolWhite = Color(0xFFFFFFFF)
val SoftMintContainer = Color(0xFFCCFBF1)

// True Black Text Inks inside Light Mode cards/screens as requested
val InkCharcoal = Color(0xFF111111)
val SlateSecondary = Color(0xFF334155)
val SlateMuted = Color(0xFF526071)
val HairlineTeal = Color(0x220D9488)

// 3D Claymorphic Extruded Depth Tokens
val PrimaryCapHighlight = Color(0xFF14B8A6)
val PrimaryBaseShadow = Color(0xFF0F766E)
val SecondaryCapBottom = Color(0xFFEEF3F8)
val SecondaryBaseLip = Color(0xFFC8D5E0)

val EmeraldDone = Color(0xFF0D9488)
val EmeraldDoneBg = Color(0x1F0D9488)
val DangerCrimson = Color(0xFFDC2626)

// Atmospheric Overlay, Scrim & Player Tokens (Translucent Ocean Teal-Blue, Never Black)
val HeroBorderTeal = Color(0x662DD4BF)
val ScrimTealTop = Color(0x280F4C5C)
val ScrimTealMid = Color(0x78135364)
val ScrimTealBottom = Color(0xBD0E4252)
val BannerScrimTop = Color(0x2E0F4C5C)
val BannerScrimMid = Color(0x80135364)
val BannerScrimBottom = Color(0xBF0E4252)
val BannerCoolWhite = Color(0xFFFFFFFF)
val BannerMintSubtitle = Color(0xFFDDF7F4)
val PlayerMintHighlight = Color(0xFF2DD4BF)
val PlayerEmeraldThumb = Color(0xFF0D9488)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF17596B)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color(0xFF084C46),
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF0F4C46),
    background = CoolWhiteBg,
    onBackground = InkCharcoal,
    surface = CardCoolWhite,
    onSurface = InkCharcoal,
    surfaceVariant = MistSurface,
    onSurfaceVariant = SlateSecondary,
    surfaceContainerLowest = CardCoolWhite,
    surfaceContainerLow = MistSurfaceLow,
    surfaceContainer = MistSurface,
    surfaceContainerHigh = MistSurfaceHigh,
    outline = HairlineTeal,
    outlineVariant = Color(0x1A0D9488),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = SageMintAccent,
    onPrimary = Color(0xFF062E2A),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFDDFBF6),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0B2A52),
    secondaryContainer = Color(0xFF1E4068),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF3E1C04),
    background = Color(0xFF123640),
    onBackground = Color(0xFFF3F8FA),
    surface = ClayMidnightSurface,
    onSurface = Color(0xFFF3F8FA),
    surfaceVariant = Color(0xFF255B6D),
    onSurfaceVariant = Color(0xFFBBD7E0),
    surfaceContainerLowest = Color(0xFF0F2D36),
    surfaceContainerLow = Color(0xFF163D47),
    surfaceContainer = Color(0xFF1E4C58),
    surfaceContainerHigh = Color(0xFF265B69),
    outline = Color(0x3D5EEAD4),
    outlineVariant = Color(0x1EFFFFFF),
    error = Color(0xFFF87171),
    onError = Color(0xFF3A0B0B)
)

val DhammaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private object DhammaFontCache {
    @Volatile
    private var cached: FontFamily? = null

    fun getPaOhFontFamily(context: Context): FontFamily {
        cached?.let { return it }
        val assetPath = "fonts/PaOhMyanmarPyum.ttf"
        val loaded = try {
            val appCtx = context.applicationContext ?: context
            appCtx.assets.open(assetPath).close()
            FontFamily(
                Font(path = assetPath, assetManager = appCtx.assets, weight = FontWeight.Normal),
                Font(path = assetPath, assetManager = appCtx.assets, weight = FontWeight.Medium),
                Font(path = assetPath, assetManager = appCtx.assets, weight = FontWeight.SemiBold),
                Font(path = assetPath, assetManager = appCtx.assets, weight = FontWeight.Bold)
            )
        } catch (_: Exception) {
            FontFamily.SansSerif
        }
        cached = loaded
        return loaded
    }
}

fun loadPaOhMyanmarFontFamily(context: Context): FontFamily =
    DhammaFontCache.getPaOhFontFamily(context)

private fun buildTypography(fontFamily: FontFamily): Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 32.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 27.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 23.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 25.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun DhammaAudioTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val fontFamily = remember(context) { loadPaOhMyanmarFontFamily(context) }
    val typography = remember(fontFamily) { buildTypography(fontFamily) }

    MaterialTheme(
        colorScheme = if (darkTheme) DhammaDarkColors else DhammaLightColors,
        typography = typography,
        shapes = DhammaShapes,
        content = content
    )
}
