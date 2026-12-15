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
// Peaceful Deep Navy + Dark Charcoal + Soft Gold Night Tokens (zero pure black, zero purple)
val DarkNavyBg = Color(0xFF0F1926)            // Restful Deep Navy Canvas
val ClayMidnightSurface = Color(0xFF172334)   // Calm Navy-Charcoal Card Surface
val ClayMidnightTop = Color(0xFF1F2E44)       // Subtle Elevated Navy-Charcoal Top Cap
val ClayMidnightLip = Color(0xFF0A121D)       // Crisp Deep Navy Depth Lip

val WarmGoldAccent = Color(0xFFE8C170)        // Soft Sanctuary Gold Accent
val WarmGoldSoft = Color(0xFFF5D896)          // Luminous Warm Gold Highlight
val WarmGoldShadow = Color(0xFF9E7A36)        // Warm Gold 3D Lip Shadow
val WarmGoldContainer = Color(0xFF2B2418)     // Muted Gold-Charcoal Container

val DarkNavyPrimaryLip = Color(0xFF144B60)    // Peaceful Deep Teal-Navy Button Lip
val DarkNavyPrimaryTop = Color(0xFF28738E)    // Peaceful Deep Teal-Navy Top Cap
val DarkNavyPrimaryBottom = Color(0xFF1A576E) // Peaceful Deep Teal-Navy Bottom Cap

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

// Translucent Sky-Aqua & Moonlit Navy Scrim / Player Tokens
val HeroBorderTeal = Color(0x809EB7FA)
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
    onPrimary = Color(0xFF081F28),
    primaryContainer = Color(0xFF173647),
    onPrimaryContainer = Color(0xFFD5F4FA),
    secondary = WarmGoldAccent,
    onSecondary = Color(0xFF211706),
    secondaryContainer = WarmGoldContainer,
    onSecondaryContainer = WarmGoldSoft,
    tertiary = WarmGoldSoft,
    onTertiary = Color(0xFF1D1505),
    tertiaryContainer = Color(0xFF253246),
    onTertiaryContainer = Color(0xFFE6EDF5),
    background = DarkNavyBg,
    onBackground = Color(0xFFEBF1F7),
    surface = ClayMidnightSurface,
    onSurface = Color(0xFFEBF1F7),
    surfaceVariant = Color(0xFF223146),
    onSurfaceVariant = Color(0xFFA9BAC9),
    surfaceContainerLowest = Color(0xFF0B131D),
    surfaceContainerLow = Color(0xFF142030),
    surfaceContainer = Color(0xFF1B293C),
    surfaceContainerHigh = Color(0xFF23344A),
    outline = Color(0xFF30435B),
    outlineVariant = Color(0xFF233246),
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
