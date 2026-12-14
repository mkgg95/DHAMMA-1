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

// Glossy 3D Pastel Clay Palette inspired by reference image (Soft Periwinkle-Ice Backdrop, Turquoise-Aqua Primary, Cream-Peach & Soft Orchid Accents, Crisp Black Text Ink)
val DeepTealPrimary = Color(0xFF2894B7)       // Glossy Turquoise-Aqua Primary #2894B7
val ForestGreenDeep = Color(0xFF7D9BF7)       // Soft Periwinkle Blue #7D9BF7
val EmeraldAccent = Color(0xFF47D4D9)         // Luminous Aqua-Cyan #47D4D9
val SageMintAccent = Color(0xFF84EEF1)        // Pastel Ice-Mint #84EEF1
val CreamParchment = Color(0xFFEEF0FC)        // Soft Periwinkle-Ice Backdrop #EEF0FC

// Pastel Orchid-Rose & Cream-Peach Accents from Reference Image
val ClayPinkAccent = Color(0xFFF49AB8)        // Soft Orchid-Rose #F49AB8
val ClayOrangeAccent = Color(0xFFFDE8B4)      // Luminous Cream-Peach #FDE8B4
// Calm Deep Slate Night Surface Tokens (Uncluttered, restful matte slate — zero pure black)
val ClayMidnightSurface = Color(0xFF19222B)   // Calm Deep Slate Card Surface
val ClayMidnightTop = Color(0xFF212C37)       // Subtle Matte Slate Top Cap
val ClayMidnightLip = Color(0xFF10171E)       // Crisp Slate Depth Lip

// Light Mode Frosted Pearl Floating Dock / Search Tokens
val LightDockTop = Color(0xFFFFFFFF)
val LightDockSurface = Color(0xFFEEF1FC)
val LightDockLip = Color(0xFFC5CEF0)
val LightDockBorder = Color(0x386684E8)

val CoolWhiteBg = Color(0xFFEEF0FC)
val MistSurfaceLow = Color(0xFFE5E9FA)
val MistSurface = Color(0xFFDCE2F8)
val MistSurfaceHigh = Color(0xFFCFD7F5)
val CardCoolWhite = Color(0xFFFFFFFF)
val SoftMintContainer = Color(0xFFDDF4FA)

// Crisp Black Text Inks inside cards/screens as requested
val InkCharcoal = Color(0xFF111111)
val SlateSecondary = Color(0xFF334155)
val SlateMuted = Color(0xFF526071)
val HairlineTeal = Color(0x286D8CE8)

// 3D Claymorphic Extruded Depth Tokens
val PrimaryCapHighlight = Color(0xFF66DFEC)
val PrimaryBaseShadow = Color(0xFF1E7594)
val SecondaryCapBottom = Color(0xFFEEF1FC)
val SecondaryBaseLip = Color(0xFFC5CEF0)

val EmeraldDone = Color(0xFF2894B7)
val EmeraldDoneBg = Color(0x1F38C6D9)
val DangerCrimson = Color(0xFFEF6B78)

// Translucent Sky-Aqua Scrim & Player Tokens
val HeroBorderTeal = Color(0x809EB7FA)
val ScrimTealTop = Color(0x18255773)
val ScrimTealMid = Color(0x561E4B66)
val ScrimTealBottom = Color(0x96163B52)
val BannerScrimTop = Color(0x1E255773)
val BannerScrimMid = Color(0x5A1E4B66)
val BannerScrimBottom = Color(0x98163B52)
val BannerCoolWhite = Color(0xFFFFFFFF)
val BannerMintSubtitle = Color(0xFFE8FAFD)
val PlayerMintHighlight = Color(0xFF84EEF1)
val PlayerEmeraldThumb = Color(0xFF47D4D9)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF4384C9)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color(0xFF0E4F6E),
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = Color(0xFFE5EAFF),
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFDDF7F8),
    onTertiaryContainer = Color(0xFF0F565A),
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
    outlineVariant = Color(0x1F6D8CE8),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = Color(0xFF56D4E4),
    onPrimary = Color(0xFF0A2229),
    primaryContainer = Color(0xFF1C3E4A),
    onPrimaryContainer = Color(0xFFCFF3FC),
    secondary = Color(0xFF8EA7F9),
    onSecondary = Color(0xFF10204A),
    secondaryContainer = Color(0xFF212D48),
    onSecondaryContainer = Color(0xFFDCE4FF),
    tertiary = Color(0xFF6AE3E6),
    onTertiary = Color(0xFF0A2B2C),
    background = Color(0xFF121820),
    onBackground = Color(0xFFEAF1F5),
    surface = ClayMidnightSurface,
    onSurface = Color(0xFFEAF1F5),
    surfaceVariant = Color(0xFF232F3B),
    onSurfaceVariant = Color(0xFF9FB2BE),
    surfaceContainerLowest = Color(0xFF0E141A),
    surfaceContainerLow = Color(0xFF172029),
    surfaceContainer = Color(0xFF1E2934),
    surfaceContainerHigh = Color(0xFF263442),
    outline = Color(0xFF2E3D4C),
    outlineVariant = Color(0xFF222E3A),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450F0F)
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
