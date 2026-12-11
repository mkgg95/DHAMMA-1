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

// 3D Claymorphic Pixar UI Kit Palette (Cloud Porcelain, Midnight Navy, Royal Violet, Coral-Pink, Orange, Teal, Blue)
val DeepTealPrimary = Color(0xFF7C3AED)       // Royal Violet #7C3AED
val ForestGreenDeep = Color(0xFF3B82F6)       // Vivid Blue #3B82F6
val EmeraldAccent = Color(0xFF14B8A6)         // Teal #14B8A6
val SageMintAccent = Color(0xFFA78BFA)        // Luminous Lavender #A78BFA
val CreamParchment = Color(0xFFF3F5FA)        // Cloud Porcelain #F3F5FA

// Additional 3D Clay Accent Swatches from Reference UI Kit
val ClayPinkAccent = Color(0xFFEC4899)        // Pink #EC4899
val ClayOrangeAccent = Color(0xFFF97316)      // Orange #F97316
val ClayMidnightSurface = Color(0xFF1B2135)   // Midnight Navy Card #1B2135
val ClayMidnightTop = Color(0xFF262E48)       // Midnight Navy Top Cap
val ClayMidnightLip = Color(0xFF0E1220)       // Midnight Navy Extruded Lip

val CoolWhiteBg = Color(0xFFF3F5FA)
val MistSurfaceLow = Color(0xFFEDF0F8)
val MistSurface = Color(0xFFE4E8F4)
val MistSurfaceHigh = Color(0xFFD7DCEE)
val CardCoolWhite = Color(0xFFFFFFFF)
val SoftMintContainer = Color(0xFFEDE9FE)

// Crisp Charcoal / Midnight Inks strictly separated from accent tints
val InkCharcoal = Color(0xFF171D30)
val SlateSecondary = Color(0xFF47516E)
val SlateMuted = Color(0xFF6B7491)
val HairlineTeal = Color(0x241B2135)

// 3D Claymorphic Extruded Depth Tokens
val PrimaryCapHighlight = Color(0xFF965CFF)
val PrimaryBaseShadow = Color(0xFF531EB8)
val SecondaryCapBottom = Color(0xFFF0F3FA)
val SecondaryBaseLip = Color(0xFFCDD5E8)

val EmeraldDone = Color(0xFF14B8A6)
val EmeraldDoneBg = Color(0x1F14B8A6)
val DangerCrimson = Color(0xFFEF4444)

// Atmospheric Overlay, Scrim & Player Tokens harmonized with Midnight Navy + Royal Violet + Pink Glow
val HeroBorderTeal = Color(0x66A78BFA)
val ScrimTealTop = Color(0x4514192C)
val ScrimTealMid = Color(0xB3191F36)
val ScrimTealBottom = Color(0xF2121729)
val BannerScrimTop = Color(0x5414192C)
val BannerScrimMid = Color(0xB3191F36)
val BannerScrimBottom = Color(0xF0121729)
val BannerCoolWhite = Color(0xFFFFFFFF)
val BannerMintSubtitle = Color(0xFFD9DEFA)
val PlayerMintHighlight = Color(0xFFA78BFA)
val PlayerEmeraldThumb = Color(0xFF7C3AED)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF1B2135)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color(0xFF3B158A),
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = Color(0xFFE0ECFF),
    onSecondaryContainer = Color(0xFF133378),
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
    outlineVariant = Color(0x1A1B2135),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = SageMintAccent,
    onPrimary = Color(0xFF1B0B42),
    primaryContainer = Color(0xFF382074),
    onPrimaryContainer = Color(0xFFF3EEFF),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0D224A),
    secondaryContainer = Color(0xFF1E2944),
    onSecondaryContainer = Color(0xFFE0ECFF),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF072926),
    background = Color(0xFF111524),
    onBackground = Color(0xFFF4F6FC),
    surface = ClayMidnightSurface,
    onSurface = Color(0xFFF4F6FC),
    surfaceVariant = Color(0xFF252D46),
    onSurfaceVariant = Color(0xFFB3BBD4),
    surfaceContainerLowest = Color(0xFF0D111E),
    surfaceContainerLow = Color(0xFF171C2E),
    surfaceContainer = Color(0xFF1F263D),
    surfaceContainerHigh = Color(0xFF2A324E),
    outline = Color(0x3D94A3B8),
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
