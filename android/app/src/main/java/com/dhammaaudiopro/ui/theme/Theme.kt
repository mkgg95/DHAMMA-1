package com.dhammaaudiopro.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.sp

// Peaceful Buddhist Minimal Warm Ivory / Soft Sand Beige / Muted Gold Palette
val WarmIvory = Color(0xFFF7F2E8)
val SoftSandBeige = Color(0xFFEFE7D8)
val CardIvory = Color(0xFFFCF9F3)
val HeaderIvory = Color(0xFFFAF6EE)
val MutedGold = Color(0xFFAD8037)
val DeepGold = Color(0xFF8C6423)
val DeepUmber = Color(0xFF2D2218)
val WarmEarth = Color(0xFF6B5A4A)
val MutedEarth = Color(0xFF8A7866)
val WarmDivider = Color(0x1F5C442A)

private val DhammaColorScheme = lightColorScheme(
    primary = MutedGold,
    onPrimary = CardIvory,
    primaryContainer = SoftSandBeige,
    onPrimaryContainer = DeepGold,
    secondary = WarmEarth,
    onSecondary = CardIvory,
    background = WarmIvory,
    onBackground = DeepUmber,
    surface = CardIvory,
    onSurface = DeepUmber,
    surfaceVariant = SoftSandBeige,
    onSurfaceVariant = WarmEarth,
    outline = WarmDivider
)

/**
 * Loads the custom Myanmar Unicode font from app/src/main/assets/fonts/PaOhMyanmarPyum.ttf.
 * Falls back gracefully to system Myanmar Unicode font if the .ttf asset has not yet been copied in.
 */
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

private fun buildDhammaTypography(fontFamily: FontFamily): Typography {
    return Typography(
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 34.sp,
            color = DeepUmber
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 29.sp,
            color = DeepUmber
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            color = DeepUmber
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 24.sp,
            color = DeepUmber
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 20.sp,
            color = WarmEarth
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            color = WarmEarth
        )
    )
}

@Composable
fun DhammaAudioProTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val fontFamily = remember(context) { loadPaOhMyanmarFontFamily(context) }
    val typography = remember(fontFamily) { buildDhammaTypography(fontFamily) }

    MaterialTheme(
        colorScheme = DhammaColorScheme,
        typography = typography,
        content = content
    )
}
