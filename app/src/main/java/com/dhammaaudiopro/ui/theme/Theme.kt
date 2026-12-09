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

// Serene Sacred Sanctuary Palette: Deep Teal, Forest Green, Emerald Green, Soft Mint, Cool White, Mist Grey, Slate & Dark Charcoal
val CoolWhiteBg = Color(0xFFF6FAF9)
val MistSurfaceLow = Color(0xFFECF4F2)
val MistSurface = Color(0xFFE2ECEA)
val MistSurfaceHigh = Color(0xFFD5E4E1)
val CardCoolWhite = Color(0xFFFFFFFF)

val DeepTealPrimary = Color(0xFF0D4F52)
val ForestGreenDeep = Color(0xFF14533C)
val EmeraldAccent = Color(0xFF107A57)
val SoftMintContainer = Color(0xFFD6EFE6)

val InkCharcoal = Color(0xFF101F20)
val SlateSecondary = Color(0xFF43595B)
val SlateMuted = Color(0xFF617779)
val HairlineTeal = Color(0x1F0D4F52)

val EmeraldDone = Color(0xFF0E7C5B)
val EmeraldDoneBg = Color(0x1A107A57)
val DangerCrimson = Color(0xFFB3261E)

// Overlay, Scrim & Player Tokens (replacing legacy warm gold/brown tones)
val HeroBorderTeal = Color(0x558EE3C6)
val ScrimTealTop = Color(0x38072628)
val ScrimTealMid = Color(0xA8093033)
val ScrimTealBottom = Color(0xEE062022)
val BannerScrimTop = Color(0x5208282A)
val BannerScrimMid = Color(0xAA08282A)
val BannerScrimBottom = Color(0xEB061F21)
val BannerCoolWhite = Color(0xFFF4FAF8)
val BannerMintSubtitle = Color(0xFFAEEBD6)
val PlayerMintHighlight = Color(0xFF8EE3C6)
val PlayerEmeraldThumb = Color(0xFF42B88D)
val PlayerDeepInk = Color(0xFF062526)
val OfflineBannerTeal = Color(0xFF0D4F52)

private val DhammaLightColors = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = CardCoolWhite,
    primaryContainer = SoftMintContainer,
    onPrimaryContainer = ForestGreenDeep,
    secondary = ForestGreenDeep,
    onSecondary = CardCoolWhite,
    secondaryContainer = MistSurface,
    onSecondaryContainer = InkCharcoal,
    tertiary = EmeraldAccent,
    onTertiary = CardCoolWhite,
    tertiaryContainer = Color(0xFFCCEBE0),
    onTertiaryContainer = Color(0xFF083827),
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
    outlineVariant = Color(0x140D4F52),
    error = DangerCrimson,
    onError = CardCoolWhite
)

private val DhammaDarkColors = darkColorScheme(
    primary = Color(0xFF6FD9B6),
    onPrimary = Color(0xFF062526),
    primaryContainer = Color(0xFF113F3E),
    onPrimaryContainer = Color(0xFFBDF5E1),
    secondary = Color(0xFF9AC4BE),
    onSecondary = Color(0xFF0A2425),
    secondaryContainer = Color(0xFF183031),
    onSecondaryContainer = Color(0xFFD4ECE8),
    tertiary = Color(0xFF42B88D),
    onTertiary = Color(0xFF052419),
    background = Color(0xFF0B1516),
    onBackground = Color(0xFFEBF4F2),
    surface = Color(0xFF122021),
    onSurface = Color(0xFFEBF4F2),
    surfaceVariant = Color(0xFF1B2E30),
    onSurfaceVariant = Color(0xFFA6BEBC),
    surfaceContainerLowest = Color(0xFF0F1B1C),
    surfaceContainerLow = Color(0xFF142426),
    surfaceContainer = Color(0xFF192C2E),
    surfaceContainerHigh = Color(0xFF21373A),
    outline = Color(0x2E8EE3C6),
    outlineVariant = Color(0x1CFFFFFF),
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
