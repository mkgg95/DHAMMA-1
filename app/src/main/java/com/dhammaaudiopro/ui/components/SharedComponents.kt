package com.dhammaaudiopro.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.LowRamProfile
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.luminance
import com.dhammaaudiopro.ui.theme.BannerCoolWhite
import com.dhammaaudiopro.ui.theme.BannerMintSubtitle
import com.dhammaaudiopro.ui.theme.BannerScrimBottom
import com.dhammaaudiopro.ui.theme.BannerScrimMid
import com.dhammaaudiopro.ui.theme.BannerScrimTop
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.ClayOrangeAccent
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
import com.dhammaaudiopro.ui.theme.CreamParchment
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DarkBackdropBottom
import com.dhammaaudiopro.ui.theme.DarkBackdropMid
import com.dhammaaudiopro.ui.theme.DarkBackdropTop
import com.dhammaaudiopro.ui.theme.DarkNavyBg
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.ForestGreenDeep
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.LightAmbientGoldGlow
import com.dhammaaudiopro.ui.theme.LightAmbientJadeGlow
import com.dhammaaudiopro.ui.theme.LightBackdropBottom
import com.dhammaaudiopro.ui.theme.LightBackdropMid
import com.dhammaaudiopro.ui.theme.LightBackdropTop
import com.dhammaaudiopro.ui.theme.LightGoldAccent
import com.dhammaaudiopro.ui.theme.LightSideFrameTint
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldShadow
import com.dhammaaudiopro.ui.theme.WarmGoldSoft
import com.dhammaaudiopro.ui.theme.CardCoolWhite
import java.text.NumberFormat
import java.util.Locale

fun formatTimeSec(totalSec: Int): String {
    if (totalSec <= 0) return "0:00"
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%d:%02d", m, s)
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(Locale.US, "%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatNumber(value: Int): String = NumberFormat.getNumberInstance(Locale.US).format(value)

@DrawableRes
fun coverDrawableForCategory(categoryIdOrSlug: String): Int {
    val key = categoryIdOrSlug.trim().lowercase()
    return when {
        key.contains("abhidhamma") || key.contains("အဘိဓမ္မာ") -> R.drawable.cover_abhidhamma_palm
        key.contains("meditation") || key.contains("တရားထိုင်") || key.contains("သမထ") -> R.drawable.cover_vipassana_hall
        key.contains("vipassana") || key.contains("ဝိပဿနာ") -> R.drawable.featured_dhamma_banner
        key.contains("magga") || key.contains("phala") || key.contains("မဂ်ဖိုလ်") ||
            key.contains("metta") || key.contains("မေတ္တ") -> R.drawable.dhamma_lotus_emblem
        key.contains("satipatthana") || key.contains("သတိပဋ္ဌာန်") -> R.drawable.bg_bagan_pagodas
        key.contains("retreat") || key.contains("တရားစခန်း") -> R.drawable.img_pagoda_kyaiktiyo
        key.contains("daily") || key.contains("နေ့စဉ်") -> R.drawable.img_pagoda_shwezigon
        key.contains("dhammacakka") || key.contains("ဓမ္မစကြာ") -> R.drawable.img_pagoda_kuthodaw
        key.contains("mangala") || key.contains("မင်္ဂလ") -> R.drawable.img_pagoda_sule
        key.contains("ratana") || key.contains("ရတန") ||
            key.contains("discourse") || key.contains("တရားပွဲ") -> R.drawable.bg_mahamuni_pagoda
        else -> R.drawable.bg_shwedagon_pagoda
    }
}

fun coverBannerAlignmentForDrawable(@DrawableRes photoRes: Int): Alignment {
    return when (photoRes) {
        R.drawable.bg_shwedagon_pagoda,
        R.drawable.bg_mahamuni_pagoda,
        R.drawable.img_pagoda_kuthodaw,
        R.drawable.img_pagoda_kyaiktiyo,
        R.drawable.img_pagoda_shwezigon,
        R.drawable.img_pagoda_sule -> BiasAlignment(0f, -0.35f)
        R.drawable.bg_bagan_pagodas -> BiasAlignment(0f, 0.05f)
        R.drawable.cover_vipassana_hall -> BiasAlignment(0f, 0.15f)
        else -> Alignment.Center
    }
}

/**
 * Layered atmospheric sanctuary canvas with multi-stop gradient, warm golden-hour & jade-mist
 * radial glows, and subtle side-edge framing so the app backdrop has depth without clutter.
 */
@Composable
fun DhammaAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (isDark) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to DarkBackdropTop,
                                0.48f to DarkBackdropMid,
                                1.00f to DarkBackdropBottom
                            )
                        )
                    )
                    // Top-right warm temple-lantern glow
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                WarmGoldAccent.copy(alpha = 0.11f),
                                WarmGoldAccent.copy(alpha = 0.03f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.08f),
                            radius = (maxOf(w, h) * 0.62f).coerceAtLeast(1f)
                        )
                    )
                    // Bottom-left & side-edge deep lagoon-teal aura
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                DarkNavyPrimaryTop.copy(alpha = 0.18f),
                                DarkNavyPrimaryBottom.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.12f, h * 0.84f),
                            radius = (maxOf(w, h) * 0.68f).coerceAtLeast(1f)
                        )
                    )
                    // Subtle side-edge framing depth
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to DarkBackdropBottom.copy(alpha = 0.36f),
                                0.12f to Color.Transparent,
                                0.88f to Color.Transparent,
                                1.00f to DarkBackdropBottom.copy(alpha = 0.36f)
                            )
                        )
                    )
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to LightBackdropTop,
                                0.48f to LightBackdropMid,
                                1.00f to LightBackdropBottom
                            )
                        )
                    )
                    // Top-right warm dawn sunlight halo
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LightAmbientGoldGlow.copy(alpha = 0.28f),
                                LightAmbientGoldGlow.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.07f),
                            radius = (maxOf(w, h) * 0.60f).coerceAtLeast(1f)
                        )
                    )
                    // Bottom-left serene lagoon-jade mist
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LightAmbientJadeGlow.copy(alpha = 0.22f),
                                LightAmbientJadeGlow.copy(alpha = 0.07f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.12f, h * 0.86f),
                            radius = (maxOf(w, h) * 0.66f).coerceAtLeast(1f)
                        )
                    )
                    // Subtle side-edge framing mist
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to LightSideFrameTint.copy(alpha = 0.28f),
                                0.10f to Color.Transparent,
                                0.90f to Color.Transparent,
                                1.00f to LightSideFrameTint.copy(alpha = 0.28f)
                            )
                        )
                    )
                }
            },
        content = content
    )
}

/**
 * Draw-phase scroll depth effect on LazyColumn items (zero extra recompositions/relayouts per frame).
 */
fun Modifier.dhammaSmoothScrollCard(
    listState: LazyListState,
    itemKey: Any
): Modifier = this.graphicsLayer {
    val layoutInfo = listState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return@graphicsLayer
    val itemSize = itemInfo.size.coerceAtLeast(1)
    val start = layoutInfo.viewportStartOffset
    val end = layoutInfo.viewportEndOffset
    val viewportSpan = (end - start).coerceAtLeast(1)
    val itemEnd = itemInfo.offset + itemSize

    // Tall items (> 80% of viewport) stay steady without shrinking near edges
    if (itemSize > viewportSpan * 0.8f && itemInfo.offset <= start + 48 && itemEnd >= end - 48) {
        return@graphicsLayer
    }

    val edgeVisibility = when {
        itemInfo.offset <= start && itemEnd >= end -> 1f
        itemInfo.offset < start -> (itemEnd - start).toFloat() / itemSize.toFloat()
        itemEnd > end -> (end - itemInfo.offset).toFloat() / itemSize.toFloat()
        else -> 1f
    }.coerceIn(0f, 1f)

    // Smoothstep curve eliminates sudden velocity snaps at edges without vertical spacing jitter
    val eased = edgeVisibility * edgeVisibility * (3f - 2f * edgeVisibility)
    val scale = 0.985f + 0.015f * eased
    scaleX = scale
    scaleY = scale
    alpha = 0.94f + 0.06f * eased
}

/**
 * Draw-phase horizontal scroll ease on LazyRow cards for fluid swipe feel without stealing gestures.
 */
fun Modifier.dhammaSmoothRowCard(
    rowState: LazyListState,
    itemKey: Any
): Modifier = this.graphicsLayer {
    val layoutInfo = rowState.layoutInfo
    val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.key == itemKey }
        ?: return@graphicsLayer
    val itemSize = itemInfo.size.coerceAtLeast(1)
    val start = layoutInfo.viewportStartOffset
    val end = layoutInfo.viewportEndOffset
    val itemEnd = itemInfo.offset + itemSize

    val edgeVisibility = when {
        itemInfo.offset < start -> (itemEnd - start).toFloat() / itemSize.toFloat()
        itemEnd > end -> (end - itemInfo.offset).toFloat() / itemSize.toFloat()
        else -> 1f
    }.coerceIn(0f, 1f)

    val eased = edgeVisibility * edgeVisibility * (3f - 2f * edgeVisibility)
    val scale = 0.975f + 0.025f * eased
    scaleX = scale
    scaleY = scale
    alpha = 0.94f + 0.06f * eased
}

private val MYANMAR_PAGODA_DRAWABLES = intArrayOf(
    R.drawable.bg_shwedagon_pagoda,
    R.drawable.img_pagoda_kyaiktiyo,
    R.drawable.bg_bagan_pagodas,
    R.drawable.img_pagoda_kuthodaw,
    R.drawable.bg_mahamuni_pagoda,
    R.drawable.img_pagoda_sule,
    R.drawable.img_pagoda_shwezigon
)

@DrawableRes
fun pagodaDrawableForSayadaw(seed: String): Int {
    val clean = seed.trim()
    if (clean.isEmpty()) return MYANMAR_PAGODA_DRAWABLES[0]
    val idx = (clean.hashCode() and 0x7FFFFFFF) % MYANMAR_PAGODA_DRAWABLES.size
    return MYANMAR_PAGODA_DRAWABLES[idx]
}

fun categoryIconForKey(key: String): ImageVector {
    val low = key.lowercase()
    return when {
        low.contains("paritta") -> Icons.Rounded.VerifiedUser
        low.contains("mangala") -> Icons.Rounded.EmojiEvents
        low.contains("ratana") -> Icons.Rounded.Diamond
        low.contains("metta") -> Icons.Rounded.Spa
        low.contains("dhammacakka") -> Icons.Rounded.TrackChanges
        low.contains("abhidhamma") -> Icons.Rounded.Psychology
        low.contains("vipassana") -> Icons.Rounded.Visibility
        low.contains("meditation") -> Icons.Rounded.SelfImprovement
        low.contains("magga") -> Icons.Rounded.AutoAwesome
        low.contains("satipatthana") -> Icons.Rounded.WbSunny
        low.contains("retreat") -> Icons.Rounded.Landscape
        low.contains("daily") -> Icons.Rounded.CalendarToday
        low.contains("discourse") -> Icons.Rounded.RecordVoiceOver
        else -> Icons.AutoMirrored.Rounded.MenuBook
    }
}

fun getInitials(name: String): String {
    val clean = name.trim()
    if (clean.isEmpty()) return "ဓ"
    val it = clean.codePoints().limit(2).toArray()
    return String(it, 0, it.size)
}

enum class BadgeTone {
    TEAL,
    EMERALD,
    CREAM_MINT,
    MIDNIGHT_TEAL,
    WARM_CRIMSON,
    SUNSET_GRADIENT,
    FACEBOOK
}

/**
 * Dimensional 3D embossed monastic medallion badge with extruded bottom lip,
 * vertical gradient cap, specular top highlight, and sanctuary icon contrast.
 */
@Composable
fun SacredIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    highlighted: Boolean = false,
    tone: BadgeTone? = null,
    contentDescription: String? = null
) {
    SacredBadgeShell(
        modifier = modifier,
        size = size,
        highlighted = highlighted,
        tone = tone
    ) { iconTint ->
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun SacredPainterBadge(
    painter: Painter,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    highlighted: Boolean = false,
    tone: BadgeTone? = null,
    contentDescription: String? = null
) {
    SacredBadgeShell(
        modifier = modifier,
        size = size,
        highlighted = highlighted,
        tone = tone
    ) { iconTint ->
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
private fun SacredBadgeShell(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    highlighted: Boolean = false,
    tone: BadgeTone? = null,
    iconContent: @Composable (Color) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val resolvedTone = tone ?: if (highlighted) BadgeTone.TEAL else BadgeTone.CREAM_MINT

    val (lipColor, startColor, endColor, topBorder, iconTint) = when (resolvedTone) {
        BadgeTone.TEAL -> if (isDark) {
            BadgeColors(
                lip = DarkNavyPrimaryLip,
                top = DarkNavyPrimaryTop,
                bottom = DarkNavyPrimaryBottom,
                borderTop = WarmGoldAccent.copy(alpha = 0.45f),
                tint = WarmGoldSoft
            )
        } else {
            BadgeColors(
                lip = PrimaryBaseShadow,
                top = PrimaryCapHighlight,
                bottom = DeepTealPrimary,
                borderTop = Color.White.copy(alpha = 0.45f),
                tint = Color.White
            )
        }
        BadgeTone.EMERALD -> if (isDark) {
            BadgeColors(
                lip = DarkNavyPrimaryLip,
                top = Color(0xFF1F636B),
                bottom = Color(0xFF154950),
                borderTop = WarmGoldAccent.copy(alpha = 0.40f),
                tint = Color(0xFFD6F7F4)
            )
        } else {
            BadgeColors(
                lip = Color(0xFF219E92),
                top = Color(0xFF7BE8DC),
                bottom = EmeraldAccent,
                borderTop = Color.White.copy(alpha = 0.58f),
                tint = Color.White
            )
        }
        BadgeTone.CREAM_MINT -> if (isDark) {
            BadgeColors(
                lip = ClayMidnightLip,
                top = ClayMidnightTop,
                bottom = ClayMidnightSurface,
                borderTop = Color.White.copy(alpha = 0.12f),
                tint = WarmGoldAccent
            )
        } else {
            BadgeColors(
                lip = SecondaryBaseLip,
                top = Color.White,
                bottom = SecondaryCapBottom,
                borderTop = Color.White,
                tint = Color(0xFF0284C7)
            )
        }
        BadgeTone.MIDNIGHT_TEAL -> if (isDark) {
            BadgeColors(
                lip = DarkNavyPrimaryLip,
                top = Color(0xFF28476B),
                bottom = Color(0xFF1B3350),
                borderTop = WarmGoldAccent.copy(alpha = 0.40f),
                tint = WarmGoldSoft
            )
        } else {
            BadgeColors(
                lip = Color(0xFF93C5FD),
                top = Color(0xFFF0F9FF),
                bottom = Color(0xFFDDF0FE),
                borderTop = Color.White,
                tint = Color(0xFF0284C7)
            )
        }
        BadgeTone.SUNSET_GRADIENT -> if (isDark) {
            BadgeColors(
                lip = WarmGoldShadow,
                top = WarmGoldSoft,
                bottom = WarmGoldAccent,
                borderTop = Color.White.copy(alpha = 0.55f),
                tint = DarkNavyBg
            )
        } else {
            BadgeColors(
                lip = Color(0xFFD97736),
                top = ClayOrangeAccent,
                bottom = ClayPinkAccent,
                borderTop = Color.White.copy(alpha = 0.62f),
                tint = Color.White
            )
        }
        BadgeTone.WARM_CRIMSON -> if (isDark) {
            BadgeColors(
                lip = Color(0xFFB91C1C),
                top = Color(0xFFF87171),
                bottom = Color(0xFFEF4444),
                borderTop = Color.White.copy(alpha = 0.45f),
                tint = Color.White
            )
        } else {
            BadgeColors(
                lip = Color(0xFFFECDD3),
                top = Color(0xFFFFF5F5),
                bottom = Color(0xFFFFE4E6),
                borderTop = Color.White,
                tint = Color(0xFFF43F5E)
            )
        }
        BadgeTone.FACEBOOK -> BadgeColors(
            lip = Color(0xFF2B7CD3),
            top = Color(0xFF93C5FD),
            bottom = ForestGreenDeep,
            borderTop = Color.White.copy(alpha = 0.60f),
            tint = Color.White
        )
    }

    val outerShape = RoundedCornerShape((size.value * 0.32f).dp)
    val capShape = RoundedCornerShape(((size.value - 3f) * 0.31f).dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = outerShape, clip = false)
            .clip(outerShape)
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(listOf(startColor, endColor)))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(topBorder, lipColor.copy(alpha = 0.35f))),
                    capShape
                ),
            contentAlignment = Alignment.Center
        ) {
            iconContent(iconTint)
        }
    }
}

private data class BadgeColors(
    val lip: Color,
    val top: Color,
    val bottom: Color,
    val borderTop: Color,
    val tint: Color
)

/**
 * 3D tactile raised/embossed card matching the app's embossed buttons with extruded depth lip,
 * luminous top highlight border, vertical sanctuary cap, and cached brushes for smooth scrolling.
 */
@Composable
fun DhammaEmbossedCard(
    modifier: Modifier = Modifier,
    shapeRadius: Dp = 22.dp,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val outlineColor = MaterialTheme.colorScheme.outline
    val resolvedRadius = shapeRadius.coerceAtLeast(18.dp)
    val outerShape = remember(resolvedRadius) { RoundedCornerShape(resolvedRadius) }
    val capShape = remember(resolvedRadius) {
        RoundedCornerShape((resolvedRadius.value - 1f).coerceAtLeast(12f).dp)
    }

    val lipColor = when {
        highlighted -> if (isDark) DarkNavyPrimaryLip else Color(0xFF288FA2)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capBrush = remember(isDark, highlighted) {
        val colors = when {
            highlighted && isDark -> listOf(Color(0xFF1E3950), ClayMidnightSurface)
            highlighted -> listOf(CardCoolWhite, Color(0xFFE4F7F8), Color(0xFFD2EFF2))
            isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
            else -> listOf(CardCoolWhite, Color(0xFFF6F8F6), SecondaryCapBottom)
        }
        Brush.verticalGradient(colors)
    }
    val borderBrush = remember(isDark, highlighted, outlineColor) {
        Brush.verticalGradient(
            listOf(
                if (highlighted) {
                    if (isDark) WarmGoldAccent.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.98f)
                } else {
                    if (isDark) WarmGoldAccent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.96f)
                },
                if (highlighted) {
                    if (isDark) WarmGoldAccent.copy(alpha = 0.36f) else HeroBorderTeal
                } else {
                    outlineColor
                }
            )
        )
    }

    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val pressed = if (interactionSource != null) interactionSource.collectIsPressedAsState().value else false
    val pressDp = if (onClick != null) {
        animateFloatAsState(
            targetValue = if (pressed) 2.8f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "cardPress"
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (pressed) 2.dp else if (highlighted) 12.dp else 9.dp,
                shape = outerShape,
                clip = false
            )
            .clip(outerShape)
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = if (isDark) 3.dp else 4.5.dp)
                .then(
                    if (onClick != null) {
                        Modifier.graphicsLayer { translationY = pressDp.dp.toPx() }
                    } else {
                        Modifier
                    }
                )
                .clip(capShape)
                .background(capBrush)
                .border(
                    width = if (highlighted) 1.4.dp else 1.2.dp,
                    brush = borderBrush,
                    shape = capShape
                )
                .then(
                    if (onClick != null && interactionSource != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                ),
            content = content
        )
    }
}

/**
 * 3D Claymorphic miniature orb indicator for chevron / open / arrow affordances inside cards and rows.
 */
@Composable
fun DhammaMiniOrbArrow(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    iconSize: Dp = 17.dp,
    highlighted: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = when {
        highlighted -> if (isDark) DarkNavyPrimaryLip else Color(0xFF47B1C4)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capGrad = when {
        highlighted && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        highlighted -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(Color.White, SecondaryCapBottom)
    }
    val iconTint = when {
        highlighted && isDark -> WarmGoldSoft
        highlighted -> Color.White
        isDark -> WarmGoldAccent
        else -> DeepTealPrimary
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 2.5.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (isDark && !highlighted) 0.09f else 0.85f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Spring-animated 3D Pixar-style puffy clay icon tile enforcing a 48dp minimum touch target.
 */
@Composable
fun AnimatedActionIconTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    highlighted: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iconTilePress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = when {
        highlighted -> if (isDark) DarkNavyPrimaryLip else Color(0xFF288FA2)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val topGrad = when {
        highlighted && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        highlighted -> listOf(Color(0xFFC5F7F4), Color(0xFF6ADBE3))
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(CardCoolWhite, SecondaryCapBottom)
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            when {
                isDark && highlighted -> WarmGoldAccent.copy(alpha = 0.58f)
                isDark -> WarmGoldAccent.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.96f)
            },
            if (highlighted) lipColor else MaterialTheme.colorScheme.outline
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 2.dp else 9.dp, shape = RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 4.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(topGrad))
                .border(1.3.dp, borderBrush, RoundedCornerShape(15.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * 3D Claymorphic Primary Pill CTA matching the glossy 3D pastel clay buttons with crisp black text.
 */
@Composable
fun DhammaRaisedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    useWarmGradient: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed && enabled) 2.8f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "raisedBtnPress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val shape = RoundedCornerShape(19.dp)
    val capShape = RoundedCornerShape(18.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    val lipColor = when {
        isDestructive -> Color(0xFFB91C1C)
        isDark && useWarmGradient -> WarmGoldShadow
        useWarmGradient -> Color(0xFFD08F38)
        isDark -> DarkNavyPrimaryLip
        else -> Color(0xFF218499)
    }
    val capBrush = when {
        isDestructive -> Brush.verticalGradient(
            listOf(Color(0xFFFCA5A5).copy(alpha = alphaMod), Color(0xFFEF4444).copy(alpha = alphaMod))
        )
        isDark && useWarmGradient -> Brush.verticalGradient(
            listOf(WarmGoldSoft.copy(alpha = alphaMod), WarmGoldAccent.copy(alpha = alphaMod))
        )
        useWarmGradient -> Brush.verticalGradient(
            listOf(Color(0xFFFFF4D2).copy(alpha = alphaMod), Color(0xFFF7CA77).copy(alpha = alphaMod))
        )
        isDark -> Brush.verticalGradient(
            listOf(
                DarkNavyPrimaryTop.copy(alpha = alphaMod),
                DarkNavyPrimaryBottom.copy(alpha = alphaMod)
            )
        )
        else -> Brush.verticalGradient(
            listOf(
                Color(0xFFC3F7F4).copy(alpha = alphaMod),
                Color(0xFF68DCE3).copy(alpha = alphaMod),
                Color(0xFF3AC0CE).copy(alpha = alphaMod)
            )
        )
    }
    val contentTint = when {
        isDestructive -> Color.White
        isDark && useWarmGradient -> DarkNavyBg
        isDark -> Color.White
        else -> InkCharcoal
    }
    val borderTopColor = when {
        isDark && !isDestructive -> WarmGoldAccent.copy(alpha = 0.50f)
        else -> Color.White.copy(alpha = 0.94f)
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else 11.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(lipColor.copy(alpha = alphaMod)),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 4.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(capShape)
                .background(capBrush)
                .border(
                    1.4.dp,
                    Brush.verticalGradient(
                        listOf(
                            borderTopColor,
                            lipColor.copy(alpha = 0.55f)
                        )
                    ),
                    capShape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3D Claymorphic Frosted-Pearl Secondary Pill with crisp black text in light mode.
 */
@Composable
fun DhammaEmbossedSecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    icon: ImageVector? = null,
    iconContentDescription: String? = null,
    iconTint: Color? = null,
    textColor: Color? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed && enabled) 2.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "secBtnPress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(CardCoolWhite, Color(0xFFF6F8F6), SecondaryCapBottom)
    }
    val resolvedIconTint = iconTint ?: if (isDark) WarmGoldSoft else LightGoldAccent.takeIf { false } ?: InkCharcoal
    val resolvedTextColor = textColor ?: if (isDark) MaterialTheme.colorScheme.onSurface else InkCharcoal
    val shape = RoundedCornerShape(19.dp)
    val capShape = RoundedCornerShape(18.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else 9.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(lipColor.copy(alpha = alphaMod)),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.3.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.12f else 0.98f),
                            MaterialTheme.colorScheme.outline
                        )
                    ),
                    capShape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = iconContentDescription,
                    tint = resolvedIconTint,
                    modifier = Modifier.size(18.dp)
                )
                if (!text.isNullOrEmpty()) {
                    Spacer(Modifier.width(6.dp))
                }
            }
            if (!text.isNullOrEmpty()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = resolvedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3D Claymorphic Filter Pill for category/topic filters with crisp black text in light mode.
 */
@Composable
fun DhammaEmbossedFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 12.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pillPress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = when {
        selected -> if (isDark) DarkNavyPrimaryLip else Color(0xFF218499)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capGrad = when {
        selected && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        selected -> listOf(Color(0xFFC3F7F4), Color(0xFF68DCE3), Color(0xFF3AC0CE))
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(CardCoolWhite, Color(0xFFF6F8F6), SecondaryCapBottom)
    }
    val labelInk = when {
        selected && isDark -> WarmGoldSoft
        selected -> InkCharcoal
        isDark -> MaterialTheme.colorScheme.onSurface
        else -> InkCharcoal
    }
    val outerShape = RoundedCornerShape(16.dp)
    val capShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .height(48.dp)
            .padding(vertical = 3.dp)
            .shadow(elevation = if (pressed) 2.dp else if (selected) 7.dp else 5.dp, shape = outerShape, clip = false)
            .clip(outerShape)
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 3.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.2.dp,
                    Brush.verticalGradient(
                        listOf(
                            when {
                                isDark && selected -> WarmGoldAccent.copy(alpha = 0.60f)
                                isDark -> Color.White.copy(alpha = 0.14f)
                                else -> Color.White.copy(alpha = 0.96f)
                            },
                            lipColor.copy(alpha = 0.55f)
                        )
                    ),
                    capShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
                .padding(horizontal = horizontalPadding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                ),
                color = labelInk,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3D Claymorphic Frosted Search Pill.
 */
@Composable
fun DhammaSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
    testTag: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val hasQuery = value.isNotEmpty()
    val lipColor = when {
        hasQuery -> if (isDark) DarkNavyPrimaryLip else Color(0xFF218499)
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(CardCoolWhite, Color(0xFFF6F8F6), SecondaryCapBottom)
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            when {
                hasQuery && isDark -> WarmGoldAccent.copy(alpha = 0.50f)
                hasQuery -> Color.White.copy(alpha = 0.96f)
                isDark -> Color.White.copy(alpha = 0.12f)
                else -> Color.White
            },
            when {
                hasQuery && isDark -> DarkNavyPrimaryLip
                hasQuery -> DeepTealPrimary.copy(alpha = 0.65f)
                isDark -> ClayMidnightLip
                else -> MaterialTheme.colorScheme.outline
            }
        )
    )
    val textInk = if (isDark) MaterialTheme.colorScheme.onSurface else InkCharcoal
    val hintInk = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (hasQuery) 11.dp else 8.dp, shape = RoundedCornerShape(21.dp), clip = false)
            .clip(RoundedCornerShape(21.dp))
            .background(lipColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.verticalGradient(capGrad))
                .border(1.3.dp, borderBrush, RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SacredIconBadge(
                icon = Icons.Rounded.Search,
                tone = if (hasQuery) BadgeTone.TEAL else BadgeTone.CREAM_MINT,
                size = 36.dp,
                iconSize = 18.dp
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 32.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = hintInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = textInk
                    ),
                    cursorBrush = SolidColor(if (isDark) WarmGoldSoft else InkCharcoal),
                    keyboardOptions = KeyboardOptions(
                        imeAction = if (onSubmit != null) ImeAction.Search else ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmit?.invoke() },
                        onDone = { onSubmit?.invoke() }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                )
            }

            if (hasQuery) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isDark) ClayMidnightTop else MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        .clickable { onValueChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "ရှင်းရန်",
                        tint = textInk,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * 3D Claymorphic circular dome button for Play/Pause actions with crisp black icon on pastel dome.
 */
@Composable
fun DhammaPlayOrb(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp,
    useEmeraldHighlight: Boolean = false
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed) 2.2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "orbPress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseShadow = when {
        isDark && useEmeraldHighlight -> WarmGoldShadow
        isDark -> DarkNavyPrimaryLip
        useEmeraldHighlight -> Color(0xFFD08F38)
        else -> Color(0xFF218499)
    }
    val capBrush = when {
        isDark && useEmeraldHighlight -> Brush.verticalGradient(listOf(WarmGoldSoft, WarmGoldAccent))
        isDark -> Brush.verticalGradient(listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom))
        useEmeraldHighlight -> Brush.verticalGradient(listOf(Color(0xFFFFF4D2), Color(0xFFF7CA77)))
        else -> Brush.verticalGradient(listOf(Color(0xFFC3F7F4), Color(0xFF68DCE3), Color(0xFF3AC0CE)))
    }
    val iconTint = when {
        isDark && useEmeraldHighlight -> DarkNavyBg
        isDark -> WarmGoldSoft
        else -> InkCharcoal
    }
    val borderTop = if (isDark) WarmGoldAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.92f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 3.dp else 10.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(baseShadow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.5.dp)
                .graphicsLayer { translationY = pressDp.dp.toPx() }
                .clip(CircleShape)
                .background(capBrush)
                .border(
                    1.3.dp,
                    Brush.verticalGradient(
                        listOf(
                            borderTop,
                            baseShadow
                        )
                    ),
                    CircleShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Atmospheric real Myanmar Pagoda banner with protective gradient scrim for effortless text legibility.
 */
@Composable
fun PagodaAtmosphereBanner(
    @DrawableRes photoRes: Int,
    photoDescription: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, HeroBorderTeal, RoundedCornerShape(22.dp))
    ) {
        val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(480, 1440)
        val reqH = with(density) { maxOf(minHeight, 168.dp).roundToPx() }.coerceIn(220, 720)
        val bannerAlignment = remember(photoRes) { coverBannerAlignmentForDrawable(photoRes) }
        val request = remember(context, photoRes, reqW, reqH) {
            ImageRequest.Builder(context)
                .data(photoRes)
                .size(reqW, reqH)
                .allowRgb565(true)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = photoDescription,
            contentScale = ContentScale.Crop,
            alignment = bannerAlignment,
            filterQuality = FilterQuality.High,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            BannerScrimTop,
                            BannerScrimMid,
                            BannerScrimBottom
                        )
                    )
                )
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = BannerCoolWhite
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BannerMintSubtitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(10.dp))
                trailing()
            }
        }
    }
}

@Composable
fun DhammaCoverImage(
    categoryId: String,
    customUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(12.dp)
) {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val lowRam = remember(context) { LowRamProfile.isLowRamDevice(context) }
    val maxPx = if (lowRam) 512 else 768
    val fallback = coverDrawableForCategory(categoryId)
    val fallbackAlignment = remember(fallback) { coverBannerAlignmentForDrawable(fallback) }
    val normalizedUrl = remember(customUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(customUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    val useRemote = normalizedUrl.startsWith("https://") && !loadFailed

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(128, maxPx)
        val reqH = with(density) { maxHeight.roundToPx() }.coerceIn(128, maxPx)
        if (useRemote) {
            val request = remember(context, normalizedUrl, reqW, reqH) {
                ImageRequest.Builder(context)
                    .data(normalizedUrl)
                    .size(reqW, reqH)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.45f),
                filterQuality = FilterQuality.High,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val fallbackRequest = remember(context, fallback, reqW, reqH) {
                ImageRequest.Builder(context)
                    .data(fallback)
                    .size(reqW, reqH)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = fallbackRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = fallbackAlignment,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun TeacherAvatar(
    name: String,
    photoUrl: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current.applicationContext
    val density = LocalDensity.current
    val lowRam = remember(context) { LowRamProfile.isLowRamDevice(context) }
    val maxPx = if (lowRam) 320 else 440
    val targetPx = with(density) { size.roundToPx() }.coerceIn(160, maxPx)
    val normalizedUrl = remember(photoUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(photoUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    var loadSucceeded by remember(normalizedUrl) { mutableStateOf(false) }
    val hasPhoto = normalizedUrl.startsWith("https://") && !loadFailed
    val pagodaRes = remember(name) { pagodaDrawableForSayadaw(name) }

    val borderBrush = Brush.linearGradient(
        if (hasPhoto) {
            listOf(
                Color.White.copy(alpha = 0.94f),
                DeepTealPrimary.copy(alpha = 0.55f)
            )
        } else {
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                SageMintAccent.copy(alpha = 0.45f)
            )
        }
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color.White)
            .border(if (hasPhoto) 2.dp else 1.5.dp, borderBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!hasPhoto || !loadSucceeded) {
            val pagodaReq = remember(context, pagodaRes, targetPx) {
                ImageRequest.Builder(context)
                    .data(pagodaRes)
                    .size(targetPx, targetPx)
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = pagodaReq,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (hasPhoto) {
            val request = remember(context, normalizedUrl, targetPx) {
                ImageRequest.Builder(context)
                    .data(normalizedUrl)
                    .size(targetPx, targetPx)
                    .allowRgb565(false)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                filterQuality = FilterQuality.High,
                onSuccess = { loadSucceeded = true },
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun EqualizerBars(modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    val transition = rememberInfiniteTransition(label = "eq")
    val h1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "b2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.35f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380), RepeatMode.Reverse),
        label = "b3"
    )
    Row(
        modifier = modifier.height(12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(h1, h2, h3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((12f * frac).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint)
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 3.dp,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 2.5.dp,
            content = content
        )
    }
}

@Composable
fun GroupedCardItemSurface(
    isFirst: Boolean,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(18.dp)
        isFirst -> RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
        isLast -> RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp)
        else -> RoundedCornerShape(0.dp)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val half = stroke / 2f
                // Left and right edges
                drawLine(borderColor, Offset(half, 0f), Offset(half, size.height), strokeWidth = stroke)
                drawLine(borderColor, Offset(size.width - half, 0f), Offset(size.width - half, size.height), strokeWidth = stroke)
                if (isFirst) {
                    drawLine(borderColor, Offset(0f, half), Offset(size.width, half), strokeWidth = stroke)
                }
                if (isLast) {
                    drawLine(borderColor, Offset(0f, size.height - half), Offset(size.width, size.height - half), strokeWidth = stroke)
                }
            }
    ) {
        content()
        if (!isLast) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun AudioTrackRow(
    audio: DhammaAudio,
    isActive: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    downloadRecord: DownloadRecord? = null,
    indexNumber: Int? = null,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: (() -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pillBg = if (isDark) ClayMidnightTop.copy(alpha = 0.85f) else SecondaryCapBottom.copy(alpha = 0.72f)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
    val isOfflineReady = downloadRecord?.status == "completed"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (indexNumber != null) {
                Text(
                    text = String.format(Locale.US, "%02d", indexNumber),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(28.dp)
                )
                Spacer(Modifier.width(8.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .shadow(elevation = if (isActive) 5.dp else 2.dp, shape = RoundedCornerShape(14.dp), clip = false)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isActive) 1.4.dp else 1.dp,
                            color = if (isActive) HeroBorderTeal else MaterialTheme.colorScheme.outline.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center
                ) {
                    DhammaCoverImage(
                        categoryId = audio.categoryId,
                        customUrl = audio.coverUrl,
                        contentDescription = audio.teacherName,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(DeepTealPrimary.copy(alpha = 0.28f))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(
                                if (isActive) DeepTealPrimary.copy(alpha = 0.94f)
                                else ClayMidnightLip.copy(alpha = 0.78f)
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isActive && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isActive && isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            lineHeight = 20.sp
                        ),
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isActive && isPlaying) {
                        Spacer(Modifier.width(6.dp))
                        EqualizerBars()
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = if (isDark) WarmGoldAccent else EmeraldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = audio.teacherName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (audio.mediaType != DhammaMediaType.AUDIO) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (audio.mediaType == DhammaMediaType.VIDEO) DeepTealPrimary.copy(alpha = 0.14f) else WarmGoldSoft.copy(alpha = 0.28f),
                        border = BorderStroke(
                            0.8.dp,
                            if (audio.mediaType == DhammaMediaType.VIDEO) DeepTealPrimary.copy(alpha = 0.35f) else WarmGoldAccent.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = if (audio.mediaType == DhammaMediaType.VIDEO) "ဗီဒီယို" else "တရားစာပေ",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (audio.mediaType == DhammaMediaType.VIDEO) DeepTealPrimary else InkCharcoal,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                if (audio.categoryName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pillBg,
                        border = BorderStroke(0.8.dp, pillBorder),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = audio.categoryName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                val formatOrDuration = buildString {
                    if (audio.mediaType == DhammaMediaType.PDF && audio.pageCount > 0) {
                        append("${formatNumber(audio.pageCount)} မျက်နှာ")
                    } else if (audio.durationSec > 0) {
                        append(formatTimeSec(audio.durationSec))
                    }
                    if (audio.format.isNotBlank()) {
                        if (isNotEmpty()) append(" · ")
                        append(audio.format)
                    }
                }
                if (formatOrDuration.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (audio.durationSec > 0 && audio.mediaType != DhammaMediaType.PDF) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = formatOrDuration,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                if (isOfflineReady) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldDoneBg,
                        border = BorderStroke(0.8.dp, EmeraldDone.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "အော့ဖ်လိုင်း",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = EmeraldDone,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onAddToPlaylist != null) {
                    IconButton(
                        onClick = onAddToPlaylist,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("add_playlist_${audio.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                            contentDescription = "Playlist ထည့်ရန်",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (onDownload != null) {
                    val status = downloadRecord?.status
                    IconButton(
                        onClick = {
                            if (status == "downloading") {
                                onCancelDownload?.invoke()
                            } else if (status != "completed") {
                                onDownload()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("download_${audio.id}")
                    ) {
                        when (status) {
                            "completed" -> Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldDoneBg)
                                    .border(1.dp, EmeraldDone.copy(alpha = 0.35f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "အော့ဖ်လိုင်း သိမ်းပြီး",
                                    tint = EmeraldDone,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            "downloading" -> Text(
                                text = "${downloadRecord.progress}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            "failed" -> Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "ပြန်လည် Download လုပ်ရန်",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                            "paused" -> Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Download ဆက်လုပ်ရန်",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "ဒေါင်းလုဒ်လုပ်မည်",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("fav_${audio.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "အကြိုက်ဆုံး",
                        tint = if (isFavorite) DangerCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistDialog(
    audio: DhammaAudio,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onAddToExisting: (playlistId: String) -> Unit,
    onCreateAndAdd: (name: String) -> Unit
) {
    var newName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Playlist ထဲသို့ ထည့်ရန်",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (playlists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(playlists, key = { it.id }) { pl ->
                            val alreadyIn = pl.audioIds.contains(audio.id)
                            GlassCard(
                                shape = RoundedCornerShape(12.dp),
                                onClick = {
                                    onAddToExisting(pl.id)
                                    onDismiss()
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${pl.audioIds.size} ပုဒ်", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (alreadyIn) {
                                        Icon(Icons.Rounded.Check, contentDescription = "ထည့်ပြီး", tint = EmeraldDone, modifier = Modifier.size(18.dp))
                                    } else {
                                        Icon(Icons.Rounded.Add, contentDescription = "ထည့်ရန်", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist အသစ် အမည်") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_playlist_name_input")
                )
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "ဖန်တီး၍ ထည့်မည်",
                icon = Icons.Rounded.Add,
                onClick = {
                    val clean = newName.trim()
                    if (clean.isNotEmpty()) {
                        onCreateAndAdd(clean)
                        onDismiss()
                    }
                },
                enabled = newName.trim().isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag("create_playlist_confirm_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
fun VideoMediaCard(
    item: DhammaAudio,
    isFavorite: Boolean,
    downloadRecord: DownloadRecord? = null,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onPauseDownload: () -> Unit = {},
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOfflineReady = downloadRecord?.status == "completed" ||
        (!item.localFilePath.isNullOrBlank())
    val status = downloadRecord?.status

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(12.dp)
            .testTag("video_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
        ) {
            DhammaCoverImage(
                categoryId = item.categoryId,
                customUrl = item.coverUrl,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(14.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.56f)
                            )
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = DeepTealPrimary.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SmartDisplay,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = buildString {
                            append(item.format.ifBlank { "VIDEO" })
                            if (item.resolution.isNotBlank()) {
                                append(" · ").append(item.resolution)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
            if (isOfflineReady) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldDoneBg,
                    border = BorderStroke(0.8.dp, EmeraldDone.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "အော့ဖ်လိုင်း",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldDone,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            DhammaPlayOrb(
                onClick = onOpen,
                icon = Icons.Rounded.PlayArrow,
                contentDescription = "ဗီဒီယို ဖွင့်ရန်",
                size = 50.dp,
                iconSize = 26.dp,
                useEmeraldHighlight = true,
                modifier = Modifier.align(Alignment.Center)
            )
            val durationOrSize = buildString {
                if (item.durationSec > 0) append(formatTimeSec(item.durationSec))
                val sizeVal = downloadRecord?.totalBytes?.takeIf { it > 0L } ?: item.fileSizeBytes
                if (sizeVal > 0L) {
                    if (isNotEmpty()) append(" · ")
                    append(formatBytes(sizeVal))
                }
            }
            if (durationOrSize.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = durationOrSize,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = DhammaDisplayFormatter.formatAudioTitle(item.title, item.section, item.categoryName),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = EmeraldAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = item.teacherName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (item.categoryName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SecondaryCapBottom.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (status == "downloading") {
                    Text(
                        text = "ဒေါင်းလုဒ် ${downloadRecord.progress}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (status == "paused") {
                    Text(
                        text = "ခေတ္တရပ် (${downloadRecord.progress}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmGoldAccent
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (status == "downloading" || status == "paused") {
                    IconButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cancel_dl_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ဒေါင်းလုဒ် ဖျက်သိမ်းရန်",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        when (status) {
                            "downloading" -> onPauseDownload()
                            "completed" -> Unit
                            else -> onDownload()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("download_${item.id}")
                ) {
                    when (status) {
                        "completed" -> Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(EmeraldDoneBg)
                                .border(1.dp, EmeraldDone.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "အော့ဖ်လိုင်း သိမ်းပြီး",
                                tint = EmeraldDone,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        "downloading" -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Download ခေတ္တရပ်မည်",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        "paused" -> Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Download ဆက်လုပ်မည်",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        "failed" -> Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "ပြန်လည် Download လုပ်ရန်",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "ဒေါင်းလုဒ်လုပ်မည်",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("fav_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "အကြိုက်ဆုံး",
                        tint = if (isFavorite) DangerCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun PdfMediaCard(
    item: DhammaAudio,
    isFavorite: Boolean,
    downloadRecord: DownloadRecord? = null,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onPauseDownload: () -> Unit = {},
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOfflineReady = downloadRecord?.status == "completed" ||
        (!item.localFilePath.isNullOrBlank())
    val status = downloadRecord?.status
    val totalPages = downloadRecord?.pageCount?.takeIf { it > 0 } ?: item.pageCount
    val sizeBytes = downloadRecord?.totalBytes?.takeIf { it > 0L } ?: item.fileSizeBytes

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(start = 12.dp, end = 6.dp, top = 12.dp, bottom = 8.dp)
            .testTag("pdf_card_${item.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(86.dp)
                    .shadow(3.dp, RoundedCornerShape(12.dp), clip = false)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, WarmGoldAccent.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .background(CreamParchment),
                contentAlignment = Alignment.Center
            ) {
                DhammaCoverImage(
                    categoryId = item.categoryId,
                    customUrl = item.coverUrl,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(12.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = DangerCrimson.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = "တရားစာပေ",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                    contentDescription = "စာအုပ် ဖတ်ရန်",
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.Center)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = DhammaDisplayFormatter.formatAudioTitle(item.title, item.section, item.categoryName),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = EmeraldAccent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = item.teacherName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val metaParts = buildString {
                    if (totalPages > 0) append("${formatNumber(totalPages)} မျက်နှာ")
                    if (sizeBytes > 0L) {
                        if (isNotEmpty()) append(" · ")
                        append(formatBytes(sizeBytes))
                    }
                    if (isEmpty()) append("တရားစာပေ")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        tint = DangerCrimson,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = metaParts,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (item.categoryName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SecondaryCapBottom.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = item.categoryName,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (isOfflineReady) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldDoneBg,
                        border = BorderStroke(0.8.dp, EmeraldDone.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "အော့ဖ်လိုင်း",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = EmeraldDone,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else if (status == "downloading") {
                    Text(
                        text = "${downloadRecord.progress}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                } else if (status == "paused") {
                    Text(
                        text = "ခေတ္တရပ် (${downloadRecord.progress}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = WarmGoldAccent
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DeepTealPrimary.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, DeepTealPrimary.copy(alpha = 0.30f))
                ) {
                    Text(
                        text = "ဖတ်ရန်",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = DeepTealPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (status == "downloading" || status == "paused") {
                    IconButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cancel_dl_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "ဒေါင်းလုဒ် ဖျက်သိမ်းရန်",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        when (status) {
                            "downloading" -> onPauseDownload()
                            "completed" -> Unit
                            else -> onDownload()
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("download_${item.id}")
                ) {
                    when (status) {
                        "completed" -> Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(EmeraldDoneBg)
                                .border(1.dp, EmeraldDone.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "အော့ဖ်လိုင်း သိမ်းပြီး",
                                tint = EmeraldDone,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        "downloading" -> Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Download ခေတ္တရပ်မည်",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                        "paused" -> Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Download ဆက်လုပ်မည်",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        "failed" -> Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "ပြန်လည် Download လုပ်ရန်",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "ဒေါင်းလုဒ်လုပ်မည်",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("fav_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "အကြိုက်ဆုံး",
                        tint = if (isFavorite) DangerCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

/**
 * Embossed circular Scroll-to-Top button aligned above the bottom navigation bar and mini-player.
 * Provides a 48.dp touch target and matches the existing light/dark tactile palette.
 */
@Composable
fun DhammaScrollToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "scroll_to_top_button"
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val topColor = if (isDark) DarkNavyPrimaryTop else PrimaryCapHighlight
    val bottomColor = if (isDark) DarkNavyPrimaryBottom else DeepTealPrimary
    val lipColor = if (isDark) DarkNavyPrimaryLip else PrimaryBaseShadow
    val iconTint = if (isDark) WarmGoldSoft else Color.White

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180)),
        exit = fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.85f, animationSpec = tween(150)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(lipColor)
                .clickable(onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 3.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.25f else 0.45f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "အပေါ်ဆုံးသို့ ပြန်တက်ရန်",
                    tint = iconTint,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

