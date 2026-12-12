package com.dhammaaudiopro.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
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
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.ForestGreenDeep
import com.dhammaaudiopro.ui.theme.HeroBorderTeal
import com.dhammaaudiopro.ui.theme.PlayerMintHighlight
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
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
    val key = categoryIdOrSlug.lowercase()
    return when {
        key.contains("paritta") || key.contains("mangala") || key.contains("ratana") ||
            key.contains("metta") || key.contains("dhammacakka") || key.contains("daily") ->
            R.drawable.bg_shwedagon_pagoda
        key.contains("vipassana") || key.contains("meditation") || key.contains("satipatthana") ||
            key.contains("retreat") ->
            R.drawable.bg_bagan_pagodas
        else -> R.drawable.bg_mahamuni_pagoda
    }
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
        BadgeTone.TEAL -> BadgeColors(
            lip = PrimaryBaseShadow,
            top = PrimaryCapHighlight,
            bottom = DeepTealPrimary,
            borderTop = Color.White.copy(alpha = 0.45f),
            tint = Color.White
        )
        BadgeTone.EMERALD -> BadgeColors(
            lip = Color(0xFF0E746C),
            top = Color(0xFF2DD4BF),
            bottom = EmeraldAccent,
            borderTop = Color.White.copy(alpha = 0.52f),
            tint = Color.White
        )
        BadgeTone.CREAM_MINT -> if (isDark) {
            BadgeColors(
                lip = ClayMidnightLip,
                top = ClayMidnightTop,
                bottom = ClayMidnightSurface,
                borderTop = Color.White.copy(alpha = 0.25f),
                tint = Color(0xFF60A5FA)
            )
        } else {
            BadgeColors(
                lip = SecondaryBaseLip,
                top = Color.White,
                bottom = SecondaryCapBottom,
                borderTop = Color.White,
                tint = ForestGreenDeep
            )
        }
        BadgeTone.MIDNIGHT_TEAL -> if (isDark) {
            BadgeColors(
                lip = Color(0xFF1D4ED8),
                top = Color(0xFF3B82F6),
                bottom = Color(0xFF2563EB),
                borderTop = Color.White.copy(alpha = 0.35f),
                tint = Color.White
            )
        } else {
            BadgeColors(
                lip = Color(0xFF93C5FD),
                top = Color(0xFFEFF6FF),
                bottom = Color(0xFFDBEAFE),
                borderTop = Color.White,
                tint = Color(0xFF1D4ED8)
            )
        }
        BadgeTone.SUNSET_GRADIENT -> BadgeColors(
            lip = Color(0xFFB45309),
            top = ClayOrangeAccent,
            bottom = ClayPinkAccent,
            borderTop = Color.White.copy(alpha = 0.55f),
            tint = Color.White
        )
        BadgeTone.WARM_CRIMSON -> if (isDark) {
            BadgeColors(
                lip = Color(0xFF7F1D1D),
                top = Color(0xFFB91C1C),
                bottom = Color(0xFF991B1B),
                borderTop = Color(0xFFFCA5A5).copy(alpha = 0.42f),
                tint = Color.White
            )
        } else {
            BadgeColors(
                lip = Color(0xFFD9B8BA),
                top = Color(0xFFFFF5F5),
                bottom = Color(0xFFFEE2E2),
                borderTop = Color.White,
                tint = ClayOrangeAccent
            )
        }
        BadgeTone.FACEBOOK -> BadgeColors(
            lip = Color(0xFF1D4ED8),
            top = Color(0xFF60A5FA),
            bottom = ForestGreenDeep,
            borderTop = Color.White.copy(alpha = 0.55f),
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
 * luminous top highlight border, vertical sanctuary cream/slate cap, and spring press-sink.
 */
@Composable
fun DhammaEmbossedCard(
    modifier: Modifier = Modifier,
    shapeRadius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.86f))
    }
    val resolvedRadius = shapeRadius.coerceAtLeast(18.dp)
    val outerShape = RoundedCornerShape(resolvedRadius)
    val capShape = RoundedCornerShape((resolvedRadius.value - 1f).coerceAtLeast(12f).dp)

    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val pressed = if (interactionSource != null) interactionSource.collectIsPressedAsState().value else false
    val pressDp = if (onClick != null) {
        animateFloatAsState(
            targetValue = if (pressed) 2.5f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "cardPress"
        ).value
    } else {
        0f
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (pressed) 3.dp else 10.dp,
                shape = outerShape,
                clip = false
            )
            .clip(outerShape)
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 3.5.dp)
                .then(if (pressDp != 0f) Modifier.offset(y = pressDp.dp) else Modifier)
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.18f else 0.98f),
                            MaterialTheme.colorScheme.outline
                        )
                    ),
                    capShape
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
        highlighted -> PrimaryBaseShadow
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capGrad = when {
        highlighted -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(Color.White, SecondaryCapBottom)
    }
    val iconTint = when {
        highlighted -> Color.White
        isDark -> SageMintAccent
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
                    Color.White.copy(alpha = if (isDark && !highlighted) 0.20f else 0.85f),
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
        highlighted -> PrimaryBaseShadow
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val topGrad = when {
        highlighted -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        isDark -> listOf(ClayMidnightTop, ClayMidnightSurface)
        else -> listOf(Color.White, SecondaryCapBottom)
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            if (highlighted) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = if (isDark) 0.22f else 0.96f),
            if (highlighted) PrimaryBaseShadow else MaterialTheme.colorScheme.outline
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 2.dp else 8.dp, shape = RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.5.dp)
                .offset(y = pressDp.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.verticalGradient(topGrad))
                .border(1.dp, borderBrush, RoundedCornerShape(15.dp))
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
 * 3D Claymorphic Primary Pill CTA matching the Pixar UI Kit "Primary Button ->" & "Gradient" buttons.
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
        targetValue = if (pressed && enabled) 2.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "raisedBtnPress"
    )
    val shape = RoundedCornerShape(18.dp)
    val capShape = RoundedCornerShape(17.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    val lipColor = when {
        isDestructive -> Color(0xFF991B1B)
        useWarmGradient -> Color(0xFFB45309)
        else -> PrimaryBaseShadow
    }
    val capBrush = when {
        isDestructive -> Brush.verticalGradient(
            listOf(Color(0xFFF87171).copy(alpha = alphaMod), Color(0xFFDC2626).copy(alpha = alphaMod))
        )
        useWarmGradient -> Brush.horizontalGradient(
            listOf(ClayOrangeAccent.copy(alpha = alphaMod), ClayPinkAccent.copy(alpha = alphaMod))
        )
        else -> Brush.verticalGradient(
            listOf(PrimaryCapHighlight.copy(alpha = alphaMod), DeepTealPrimary.copy(alpha = alphaMod))
        )
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else 10.dp,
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
                .offset(y = pressDp.dp)
                .clip(capShape)
                .background(capBrush)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            lipColor.copy(alpha = 0.50f)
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
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3D Claymorphic Cloud-White Secondary Pill matching the Pixar UI Kit "Secondary" / "Ghost Button".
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
        targetValue = if (pressed && enabled) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "secBtnPress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = if (isDark) ClayMidnightLip else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom)
    }
    val resolvedIconTint = iconTint ?: if (isDark) SageMintAccent else DeepTealPrimary
    val resolvedTextColor = textColor ?: if (isDark) Color.White else DeepTealPrimary
    val shape = RoundedCornerShape(18.dp)
    val capShape = RoundedCornerShape(17.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else 7.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(lipColor.copy(alpha = alphaMod)),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 3.5.dp)
                .offset(y = pressDp.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.24f else 0.98f),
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
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = resolvedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3D Midnight-Navy Clay Search Pill matching the Pixar UI Kit dark Search bar.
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
        hasQuery -> PrimaryBaseShadow
        isDark -> ClayMidnightLip
        else -> SecondaryBaseLip
    }
    val capGrad = if (isDark) {
        listOf(ClayMidnightTop, ClayMidnightSurface)
    } else {
        listOf(Color.White, SecondaryCapBottom)
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            when {
                hasQuery -> SageMintAccent.copy(alpha = 0.85f)
                isDark -> Color.White.copy(alpha = 0.18f)
                else -> Color.White
            },
            when {
                hasQuery -> DeepTealPrimary.copy(alpha = 0.65f)
                isDark -> ClayMidnightLip
                else -> MaterialTheme.colorScheme.outline
            }
        )
    )
    val textInk = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val hintInk = if (isDark) Color(0xFFA7C6C2) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (hasQuery) 10.dp else 7.dp, shape = RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(lipColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 3.5.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Brush.verticalGradient(capGrad))
                .border(1.2.dp, borderBrush, RoundedCornerShape(19.dp))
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
                    cursorBrush = SolidColor(if (isDark) SageMintAccent else DeepTealPrimary),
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
 * 3D Claymorphic circular dome button for Play/Pause actions.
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
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "orbPress"
    )
    val baseShadow = if (useEmeraldHighlight) Color(0xFFB45309) else PrimaryBaseShadow
    val capBrush = if (useEmeraldHighlight) {
        Brush.verticalGradient(listOf(ClayOrangeAccent, ClayPinkAccent))
    } else {
        Brush.verticalGradient(listOf(PrimaryCapHighlight, DeepTealPrimary))
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 3.dp else 9.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(baseShadow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .offset(y = pressDp.dp)
                .clip(CircleShape)
                .background(capBrush)
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.45f),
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
                tint = Color.White,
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
        val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(320, 960)
        val reqH = with(density) { maxOf(minHeight, 160.dp).roundToPx() }.coerceIn(180, 480)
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
            filterQuality = FilterQuality.Medium,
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val fallback = coverDrawableForCategory(categoryId)
    val normalizedUrl = remember(customUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(customUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    val useRemote = normalizedUrl.startsWith("https://") && !loadFailed

    BoxWithConstraints(
        modifier = modifier
            .clip(shape)
            .background(if (useRemote) Color.White else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        val reqW = with(density) { maxWidth.roundToPx() }.coerceIn(96, 600)
        val reqH = with(density) { maxHeight.roundToPx() }.coerceIn(96, 600)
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
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                filterQuality = FilterQuality.Medium,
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
                filterQuality = FilterQuality.Medium,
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = with(density) { size.roundToPx() }.coerceIn(96, 360)
    val normalizedUrl = remember(photoUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(photoUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    var loadSucceeded by remember(normalizedUrl) { mutableStateOf(false) }
    val hasPhoto = normalizedUrl.startsWith("https://") && !loadFailed
    val pagodaRes = remember(name) { pagodaDrawableForSayadaw(name) }

    val borderBrush = Brush.linearGradient(
        if (hasPhoto) {
            listOf(
                Color.White.copy(alpha = 0.92f),
                SageMintAccent.copy(alpha = 0.72f)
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
                    .allowRgb565(true)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.Center,
                filterQuality = FilterQuality.Medium,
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
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (indexNumber != null) {
            Text(
                text = String.format(Locale.US, "%02d", indexNumber),
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(24.dp)
            )
            Spacer(Modifier.width(6.dp))
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onPlay),
                contentAlignment = Alignment.Center
            ) {
                DhammaCoverImage(
                    categoryId = audio.categoryId,
                    customUrl = audio.coverUrl,
                    contentDescription = audio.teacherName,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ClayMidnightLip.copy(alpha = if (isActive) 0.48f else 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isActive && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isActive && isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                        tint = if (isActive) PlayerMintHighlight else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = audio.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive && isPlaying) {
                    Spacer(Modifier.width(6.dp))
                    EqualizerBars()
                }
            }
            Spacer(Modifier.height(2.dp))
            val meta = buildString {
                append(audio.teacherName)
                if (audio.categoryName.isNotBlank()) append(" · ").append(audio.categoryName)
                if (audio.durationSec > 0) append(" · ").append(formatTimeSec(audio.durationSec))
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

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
                    modifier = Modifier.size(20.dp)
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
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(EmeraldDoneBg)
                            .border(1.dp, EmeraldDone.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Offline သိမ်းပြီး",
                            tint = EmeraldDone,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    "downloading" -> Text(
                        text = "${downloadRecord.progress}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Offline Download",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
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
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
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
                    text = audio.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
