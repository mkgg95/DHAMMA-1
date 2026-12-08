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

// Exact Monastic Ivory, Sandalwood Linen & Antique Bronze palette from src/index.css
val IvoryBg = Color(0xFFF6F2E9)
val IvoryHeader = Color(0xFFFAF6EE)
val WarmBeige = Color(0xFFEDE6D8)
val SandColor = Color(0xFFE3DAC8)
val CardPorcelain = Color(0xFFFCFBF7)
val InkPrimary = Color(0xFF241C14)
val InkSecondary = Color(0xFF5E4E3E)
val InkMuted = Color(0xFF7E6E5C)
val GoldAccent = Color(0xFF9F742C)
val GoldBright = Color(0xFFAD8037)
val GoldDeep = Color(0xFF805B1E)
val GoldBadgeBg = Color(0xFFF1EADB)
val HairlineWarm = Color(0x1F4A3928)
val EmeraldDone = Color(0xFF1F6E4A)
val EmeraldDoneBg = Color(0x1A1F6E4A)
val DangerCrimson = Color(0xFF9E2B25)

private val DhammaLightColors = lightColorScheme(
    primary = GoldAccent,
    onPrimary = CardPorcelain,
    primaryContainer = GoldBadgeBg,
    onPrimaryContainer = GoldDeep,
    secondary = InkSecondary,
    onSecondary = CardPorcelain,
    secondaryContainer = WarmBeige,
    onSecondaryContainer = InkPrimary,
    tertiary = GoldBright,
    onTertiary = CardPorcelain,
    background = IvoryBg,
    onBackground = InkPrimary,
    surface = CardPorcelain,
    onSurface = InkPrimary,
    surfaceVariant = WarmBeige,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CardPorcelain,
    surfaceContainerLow = IvoryHeader,
    surfaceContainer = WarmBeige,
    surfaceContainerHigh = SandColor,
    outline = HairlineWarm,
    outlineVariant = Color(0x144A3928),
    error = DangerCrimson,
    onError = CardPorcelain
)

private val DhammaDarkColors = darkColorScheme(
    primary = Color(0xFFD9A14A),
    onPrimary = Color(0xFF1A130B),
    primaryContainer = Color(0xFF332615),
    onPrimaryContainer = Color(0xFFECC278),
    secondary = Color(0xFFCBBBA4),
    onSecondary = Color(0xFF1E1710),
    background = Color(0xFF14110D),
    onBackground = Color(0xFFF2EFE9),
    surface = Color(0xFF1D1813),
    onSurface = Color(0xFFF2EFE9),
    surfaceVariant = Color(0xFF2A221A),
    onSurfaceVariant = Color(0xFFB5A796),
    outline = Color(0x2EFFFFFF),
    error = Color(0xFFE57373),
    onError = Color(0xFF1F0C0C)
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
