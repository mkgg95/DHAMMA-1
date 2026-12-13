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

// Light, Clear & Airy 3D Clay Sanctuary Palette (Soft Ice-Porcelain, Pure Black Text Ink, Clear Sky-Aqua, Pastel Mint, Soft Apricot - Zero Purple, Zero Dark/Heavy UI)
val DeepTealPrimary = Color(0xFF2AA7CA)       // Clear Airy Sky-Aqua #2AA7CA
val ForestGreenDeep = Color(0xFF60A5FA)       // Soft Sky Blue #60A5FA
val EmeraldAccent = Color(0xFF4CC9BC)         // Clear Soft Aqua-Mint #4CC9BC
val SageMintAccent = Color(0xFF7CE7DC)        // Light Pastel Mint #7CE7DC
val CreamParchment = Color(0xFFF5FAFD)        // Airy Ice-Porcelain #F5FAFD

// Light Pastel Apricot & Translucent Sky-Ocean Glass Tokens (Not Dark or Heavy)
val ClayPinkAccent = Color(0xFFFB923C)        // Soft Warm Apricot #FB923C
val ClayOrangeAccent = Color(0xFFFDBA74)      // Light Pastel Peach #FDBA74
// Calm Deep Slate Night Surface Tokens (Uncluttered, restful matte slate — zero purple, zero pure black)
val ClayMidnightSurface = Color(0xFF1A232A)   // Calm Deep Slate Card Surface
val ClayMidnightTop = Color(0xFF212C34)       // Subtle Matte Slate Top Cap
val ClayMidnightLip = Color(0xFF10171C)       // Crisp Slate Depth Lip

// Light Mode Porcelain Floating Dock / Search Tokens
val LightDockTop = Color(0xFFFFFFFF)
val LightDockSurface = Color(0xFFF1F8FD)
val LightDockLip = Color(0xFFCDE2F0)
val LightDockBorder = Color(0x3338B6DA)

val CoolWhiteBg = Color(0xFFF5FAFD)
val MistSurfaceLow = Color(0xFFEDF6FC)
val MistSurface = Color(0xFFE3F0F9)
val MistSurfaceHigh = Color(0xFFD5E8F5)
val CardCoolWhite = Color(0xFFFFFFFF)
val SoftMintContainer = Color(0xFFDDF4FB)

// Crisp Black Text Inks inside cards/screens as requested
val InkCharcoal = Color(0xFF111111)
val SlateSecondary = Color(0xFF334155)
val SlateMuted = Color(0xFF526071)
val HairlineTeal = Color(0x2238B6DA)

// 3D Claymorphic Extruded Depth Tokens (Light & Airy)
val PrimaryCapHighlight = Color(0xFF5DCBE8)
val PrimaryBaseShadow = Color(0xFF238DAC)
val SecondaryCapBottom = Color(0xFFF0F7FC)
val SecondaryBaseLip = Color(0xFFCDE2F0)

val EmeraldDone = Color(0xFF28A9C8)
val EmeraldDoneBg = Color(0x1F38B6DA)
val DangerCrimson = Color(0xFFEF6B6B)

// Translucent Light Sky-Mist Scrim & Player Tokens (Clear, Never Dark/Murky)
val HeroBorderTeal = Color(0x7099E2F8)
val ScrimTealTop = Color(0x18388BB0)
val ScrimTealMid = Color(0x52317E9F)
val ScrimTealBottom = Color(0x8E256987)
val BannerScrimTop = Color(0x1A388BB0)
val BannerScrimMid = Color(0x56317E9F)
val BannerScrimBottom = Color(0x94256987)
val BannerCoolWhite = Color(0xFFFFFFFF)
val BannerMintSubtitle = Color(0xFFE6F9FD)
val PlayerMintHighlight = Color(0xFF7CE7DC)
val PlayerEmeraldThumb = Color(0xFF38B6DA)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF3A8FB5)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = Color(0xFF0E4F6E),
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFD9F7F4),
    onTertiaryContainer = Color(0xFF0F5650),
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
    outlineVariant = Color(0x1A38B6DA),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = Color(0xFF4CC3E0),
    onPrimary = Color(0xFF0A2229),
    primaryContainer = Color(0xFF1C3E4A),
    onPrimaryContainer = Color(0xFFCFF3FC),
    secondary = Color(0xFF7CC8F8),
    onSecondary = Color(0xFF0D283A),
    secondaryContainer = Color(0xFF1E3746),
    onSecondaryContainer = Color(0xFFD8EFFB),
    tertiary = Color(0xFF5CD0C4),
    onTertiary = Color(0xFF0A2B28),
    background = Color(0xFF12191F),
    onBackground = Color(0xFFEAF1F5),
    surface = ClayMidnightSurface,
    onSurface = Color(0xFFEAF1F5),
    surfaceVariant = Color(0xFF233039),
    onSurfaceVariant = Color(0xFF9FB2BE),
    surfaceContainerLowest = Color(0xFF0E1419),
    surfaceContainerLow = Color(0xFF172026),
    surfaceContainer = Color(0xFF1E2931),
    surfaceContainerHigh = Color(0xFF26343E),
    outline = Color(0xFF2C3B45),
    outlineVariant = Color(0xFF222F38),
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
