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

// Sacred Sanctuary Dhamma Palette (from selected image palette #114B5F, #1A946F, #88D398, #F3E8D2)
val DeepTealPrimary = Color(0xFF114B5F)
val ForestGreenDeep = Color(0xFF125A4F)
val EmeraldAccent = Color(0xFF1A946F)
val SageMintAccent = Color(0xFF88D398)
val CreamParchment = Color(0xFFF3E8D2)

val CoolWhiteBg = Color(0xFFFAF6EE)
val MistSurfaceLow = Color(0xFFF6EFE0)
val MistSurface = Color(0xFFEDE2CC)
val MistSurfaceHigh = Color(0xFFE3D5B9)
val CardCoolWhite = Color(0xFFFFFFFF)
val SoftMintContainer = Color(0xFFD9F2DF)

// Neutral ink tokens kept strictly distinct from icon accent colors
val InkCharcoal = Color(0xFF131D21)
val SlateSecondary = Color(0xFF3E4C52)
val SlateMuted = Color(0xFF5D6B71)
val HairlineTeal = Color(0x26114B5F)

// 3D Tactile Embossed Button Depth Tokens
val PrimaryCapHighlight = Color(0xFF1A6883)
val PrimaryBaseShadow = Color(0xFF0A313F)
val SecondaryCapBottom = Color(0xFFF3E8D2)
val SecondaryBaseLip = Color(0xFFD2C2A3)

val EmeraldDone = Color(0xFF1A946F)
val EmeraldDoneBg = Color(0x1F1A946F)
val DangerCrimson = Color(0xFFB3261E)

// Overlay, Scrim & Player Tokens harmonized with #114B5F / #1A946F / #88D398 / #F3E8D2
val HeroBorderTeal = Color(0x6688D398)
val ScrimTealTop = Color(0x3D0B2E3A)
val ScrimTealMid = Color(0xAA0E3947)
val ScrimTealBottom = Color(0xF0092630)
val BannerScrimTop = Color(0x520B2E3A)
val BannerScrimMid = Color(0xAD0E3947)
val BannerScrimBottom = Color(0xEE092630)
val BannerCoolWhite = Color(0xFFFAF6EE)
val BannerMintSubtitle = Color(0xFFD7F4DF)
val PlayerMintHighlight = Color(0xFF88D398)
val PlayerEmeraldThumb = Color(0xFF1A946F)
val PlayerDeepInk = Color(0xFFFFFFFF)
val OfflineBannerTeal = Color(0xFF114B5F)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = InkCharcoal,
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = CreamParchment,
    onSecondaryContainer = InkCharcoal,
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFCFEEE0),
    onTertiaryContainer = InkCharcoal,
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
    outlineVariant = Color(0x18114B5F),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = SageMintAccent,
    onPrimary = Color(0xFF07232C),
    primaryContainer = Color(0xFF114B5F),
    onPrimaryContainer = Color(0xFFFAF6EE),
    secondary = Color(0xFF9AC5C8),
    onSecondary = Color(0xFF0A2229),
    secondaryContainer = Color(0xFF183640),
    onSecondaryContainer = CreamParchment,
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    background = Color(0xFF0A161B),
    onBackground = Color(0xFFF5F1E8),
    surface = Color(0xFF11232A),
    onSurface = Color(0xFFF5F1E8),
    surfaceVariant = Color(0xFF1A313A),
    onSurfaceVariant = Color(0xFFBAC6CA),
    surfaceContainerLowest = Color(0xFF0D1B21),
    surfaceContainerLow = Color(0xFF13262E),
    surfaceContainer = Color(0xFF18303A),
    surfaceContainerHigh = Color(0xFF203B46),
    outline = Color(0x3888D398),
    outlineVariant = Color(0x1EFFFFFF),
    error = Color(0xFFF28B82),
    onError = Color(0xFF330C09)
)

val DhammaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun loadPaOhMyanmarFontFamily(context: Context): FontFamily {
    val assetPath = "fonts/PaOhMyanmarPyum.ttf"
    return try {
        context.assets.open(assetPath).close()
        FontFamily(
            Font(path = assetPath, assetManager = context.assets, weight = FontWeight.Normal),
            Font(path = assetPath, assetManager = context.assets, weight = FontWeight.Medium),
            Font(path = assetPath, assetManager = context.assets, weight = FontWeight.SemiBold),
            Font(path = assetPath, assetManager = context.assets, weight = FontWeight.Bold)
        )
    } catch (_: Exception) {
        FontFamily.SansSerif
    }
}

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
