package com.dhammaaudiopro.ui.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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

// Sacred Dawn Ivory & Jade-Lagoon Light Palette + Moonlit Indigo-Jade & Sanctuary Gold Dark Palette
val DeepTealPrimary = Color(0xFF1E849A)       // Luminous Jade-Lagoon Primary
val ForestGreenDeep = Color(0xFF3E7CB1)       // Clean Sapphire-Slate Accent
val EmeraldAccent = Color(0xFF2CB5AC)         // Vibrant Lotus-Jade Accent
val SageMintAccent = Color(0xFF91ECE6)        // Soft Jade-Mint Highlight
val CreamParchment = Color(0xFFF6F2E8)        // Warm Dawn Ivory Silk

// Warm Lotus-Gold & Dawn-Rose Accents
val ClayPinkAccent = Color(0xFFF299AE)        // Soft Dawn-Lotus Rose
val ClayOrangeAccent = Color(0xFFFDE6B0)      // Luminous Amber-Cream
val LightGoldAccent = Color(0xFFC58A28)       // Antique Pagoda Gold Accent
val LightGoldSoft = Color(0xFFFBF0D9)         // Soft Dawn Gold Highlight

// Layered Atmospheric Backdrop Gradient & Ambient Glow Tokens (Light Mode)
val LightBackdropTop = Color(0xFFF9F4EA)      // Warm Dawn Ivory-Sand (frames Top Header)
val LightBackdropMid = Color(0xFFF1F5F4)      // Serene Lotus-Jade Pearl
val LightBackdropBottom = Color(0xFFE2EDF1)   // Calm Lagoon-Porcelain (frames Bottom Nav)
val LightAmbientGoldGlow = Color(0xFFF3CF88)  // Top-right warm golden-hour aura
val LightAmbientJadeGlow = Color(0xFF7FD4DF)  // Bottom-left & side jade mist aura
val LightSideFrameTint = Color(0xFFD5E4EA)    // Subtle outer side-edge framing tint

// Peaceful Deep Indigo-Slate + Soft Gold Night Tokens (zero pure black, zero purple)
val DarkNavyBg = Color(0xFF0F1B2B)            // Restful Moonlit Indigo-Navy Canvas
val DarkBackdropTop = Color(0xFF0F1B2B)       // Top Moonlit Indigo Sky
val DarkBackdropMid = Color(0xFF132336)       // Mid Deep Slate-Teal Night
val DarkBackdropBottom = Color(0xFF0B1522)    // Bottom Calm Abyssal Slate
val ClayMidnightSurface = Color(0xFF162436)   // Calm Navy-Slate Card Surface
val ClayMidnightTop = Color(0xFF1F3147)       // Elevated Navy-Slate Top Cap
val ClayMidnightLip = Color(0xFF0A121D)       // Crisp Deep Navy Depth Lip

val WarmGoldAccent = Color(0xFFE8C170)        // Soft Sanctuary Gold Accent
val WarmGoldSoft = Color(0xFFF6DCA0)          // Luminous Warm Gold Highlight
val WarmGoldShadow = Color(0xFF997530)        // Warm Gold 3D Lip Shadow
val WarmGoldContainer = Color(0xFF2A2317)     // Muted Gold-Charcoal Container

val DarkNavyPrimaryLip = Color(0xFF124354)    // Peaceful Deep Teal-Navy Button Lip
val DarkNavyPrimaryTop = Color(0xFF287C94)    // Peaceful Deep Teal-Navy Top Cap
val DarkNavyPrimaryBottom = Color(0xFF1A5A6E) // Peaceful Deep Teal-Navy Bottom Cap

// Light Mode Frosted Porcelain Floating Dock / Search Tokens
val LightDockTop = Color(0xFFFFFDF9)
val LightDockSurface = Color(0xFFEBF2F4)
val LightDockLip = Color(0xFFBDD1D8)
val LightDockBorder = Color(0x452A869B)

val CoolWhiteBg = Color(0xFFF3F3EE)
val MistSurfaceLow = Color(0xFFF0F4F3)
val MistSurface = Color(0xFFE4ECEE)
val MistSurfaceHigh = Color(0xFFD5E2E6)
val CardCoolWhite = Color(0xFFFFFDF9)
val SoftMintContainer = Color(0xFFDDF4F5)

// Crisp Black Text Inks inside cards/screens for effortless contrast
val InkCharcoal = Color(0xFF111111)
val SlateSecondary = Color(0xFF314152)
val SlateMuted = Color(0xFF516170)
val HairlineTeal = Color(0x302B7A8C)

// 3D Claymorphic Extruded Depth Tokens
val PrimaryCapHighlight = Color(0xFF6CDCE6)
val PrimaryBaseShadow = Color(0xFF156275)
val SecondaryCapBottom = Color(0xFFEDF3F4)
val SecondaryBaseLip = Color(0xFFC3D5DA)

val EmeraldDone = Color(0xFF1E849A)
val EmeraldDoneBg = Color(0x222CB5AC)
val DangerCrimson = Color(0xFFEB5E6C)

// Translucent Sky-Aqua & Moonlit Navy Scrim / Player Tokens
val HeroBorderTeal = Color(0x805AAEC0)
val ScrimTealTop = Color(0x18255773)
val ScrimTealMid = Color(0x561E4B66)
val ScrimTealBottom = Color(0x96163B52)
val DarkPlayerScrimTop = Color(0x660B1522)
val DarkPlayerScrimMid = Color(0xAA0D1826)
val DarkPlayerScrimBottom = Color(0xE009111C)
val BannerScrimTop = Color(0x1E255773)
val BannerScrimMid = Color(0x5A1E4B66)
val BannerScrimBottom = Color(0x98163B52)
val BannerCoolWhite = Color(0xFFFFFFFF)
val BannerMintSubtitle = Color(0xFFEBF9FC)
val PlayerMintHighlight = Color(0xFF91ECE6)
val PlayerEmeraldThumb = Color(0xFF2CB5AC)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF296E88)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color(0xFF0C4A5C),
    secondary = LightGoldAccent,
    onSecondary = CardCoolWhite,
    secondaryContainer = LightGoldSoft,
    onSecondaryContainer = Color(0xFF5C3D0B),
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFDDF7F6),
    onTertiaryContainer = Color(0xFF0E5456),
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
    outlineVariant = Color(0x242B7A8C),
    error = DangerCrimson,
    onError = CardCoolWhite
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

@Suppress("UNUSED_PARAMETER")
@Composable
fun DhammaAudioTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val fontFamily = remember(context) { loadPaOhMyanmarFontFamily(context) }
    val typography = remember(fontFamily) { buildTypography(fontFamily) }

    MaterialTheme(
        colorScheme = DhammaLightColors,
        typography = typography,
        shapes = DhammaShapes,
        content = content
    )
}
