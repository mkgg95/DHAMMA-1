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
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.dhammaaudiopro.R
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
import com.dhammaaudiopro.ui.theme.CreamParchment
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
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

fun categoryIconForKey(key: String): ImageVector {
    val low = key.lowercase()
    return when {
        low.contains("paritta") || low.contains("mangala") || low.contains("ratana") ||
            low.contains("dhammacakka") || low.contains("abhidhamma") -> Icons.AutoMirrored.Rounded.MenuBook
        low.contains("metta") -> Icons.Rounded.Spa
        low.contains("meditation") || low.contains("vipassana") -> Icons.Rounded.SelfImprovement
        low.contains("magga") -> Icons.Rounded.AutoAwesome
        low.contains("satipatthana") -> Icons.Rounded.WbSunny
        low.contains("retreat") -> Icons.Rounded.Landscape
        low.contains("daily") -> Icons.Rounded.GraphicEq
        else -> Icons.Rounded.RecordVoiceOver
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
            borderTop = SageMintAccent.copy(alpha = 0.55f),
            tint = SageMintAccent
        )
        BadgeTone.EMERALD -> BadgeColors(
            lip = Color(0xFF0E5E46),
            top = Color(0xFF28B589),
            bottom = EmeraldAccent,
            borderTop = Color.White.copy(alpha = 0.50f),
            tint = Color.White
        )
        BadgeTone.CREAM_MINT -> if (isDark) {
            BadgeColors(
                lip = Color(0xFF071318),
                top = Color(0xFF1F3B47),
                bottom = Color(0xFF142831),
                borderTop = Color.White.copy(alpha = 0.25f),
                tint = SageMintAccent
            )
        } else {
            BadgeColors(
                lip = SecondaryBaseLip,
                top = Color.White,
                bottom = SecondaryCapBottom,
                borderTop = Color.White,
                tint = EmeraldAccent
            )
        }
        BadgeTone.MIDNIGHT_TEAL -> BadgeColors(
            lip = Color(0xFF06161C),
            top = Color(0xFF194B5C),
            bottom = Color(0xFF0D2B36),
            borderTop = CreamParchment.copy(alpha = 0.45f),
            tint = CreamParchment
        )
        BadgeTone.WARM_CRIMSON -> if (isDark) {
            BadgeColors(
                lip = Color(0xFF180808),
                top = Color(0xFF3E1C1D),
                bottom = Color(0xFF291112),
                borderTop = Color(0xFFF28B82).copy(alpha = 0.35f),
                tint = Color(0xFFF28B82)
            )
        } else {
            BadgeColors(
                lip = Color(0xFFD9B8B6),
                top = Color(0xFFFFF7F6),
                bottom = Color(0xFFFAE2E0),
                borderTop = Color.White,
                tint = DangerCrimson
            )
        }
        BadgeTone.FACEBOOK -> BadgeColors(
            lip = Color(0xFF0D4A9E),
            top = Color(0xFF3D8BFF),
            bottom = Color(0xFF1877F2),
            borderTop = Color.White.copy(alpha = 0.55f),
            tint = Color.White
        )
    }

    val outerShape = RoundedCornerShape((size.value * 0.30f).dp)
    val capShape = RoundedCornerShape(((size.value - 2.5f) * 0.29f).dp)
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = outerShape, clip = false)
            .clip(outerShape)
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 2.5.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(listOf(startColor, endColor)))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(topBorder, lipColor.copy(alpha = 0.45f))),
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
    shapeRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardPress"
    )
    val lipColor = if (isDark) Color(0xFF061116) else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(Color(0xFF172F38), Color(0xFF10222A))
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.62f))
    }
    val outerShape = RoundedCornerShape(shapeRadius)
    val capShape = RoundedCornerShape((shapeRadius.value - 1f).coerceAtLeast(8f).dp)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (pressed && onClick != null) 2.dp else 6.dp,
                shape = outerShape,
                clip = false
            )
            .clip(outerShape)
            .background(lipColor),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 3.dp)
                .offset(y = pressDp.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.18f else 0.96f),
                            MaterialTheme.colorScheme.outline
                        )
                    ),
                    capShape
                )
                .then(
                    if (onClick != null) {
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
 * 3D embossed miniature orb indicator for chevron / open / arrow affordances inside cards and rows.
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
        isDark -> Color(0xFF071318)
        else -> SecondaryBaseLip
    }
    val capGrad = when {
        highlighted -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        isDark -> listOf(Color(0xFF1F3B47), Color(0xFF142831))
        else -> listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.85f))
    }
    val iconTint = when {
        highlighted -> SageMintAccent
        isDark -> SageMintAccent
        else -> EmeraldAccent
    }
    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = 3.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 2.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Color.White.copy(alpha = if (isDark && !highlighted) 0.20f else 0.72f),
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
 * Spring-animated 3D raised/embossed icon surface enforcing a 48dp minimum touch target.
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
        targetValue = if (pressed) 2f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "iconTilePress"
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val lipColor = when {
        highlighted -> PrimaryBaseShadow
        isDark -> Color(0xFF071318)
        else -> SecondaryBaseLip
    }
    val topGrad = when {
        highlighted -> listOf(PrimaryCapHighlight, DeepTealPrimary)
        isDark -> listOf(Color(0xFF1C3540), Color(0xFF13262E))
        else -> listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.72f))
    }
    val borderBrush = Brush.verticalGradient(
        listOf(
            if (highlighted) SageMintAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = if (isDark) 0.22f else 0.9f),
            if (highlighted) PrimaryBaseShadow else MaterialTheme.colorScheme.outline
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 2.dp else 6.dp, shape = RoundedCornerShape(15.dp), clip = false)
            .clip(RoundedCornerShape(15.dp))
            .background(lipColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 3.dp)
                .offset(y = pressDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(topGrad))
                .border(1.dp, borderBrush, RoundedCornerShape(14.dp))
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
 * 3D embossed/raised primary CTA button with luminous icon tint strictly separated from crisp text color.
 */
@Composable
fun DhammaRaisedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressDp by animateFloatAsState(
        targetValue = if (pressed && enabled) 2.5f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "raisedBtnPress"
    )
    val shape = RoundedCornerShape(15.dp)
    val capShape = RoundedCornerShape(14.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    val lipColor = if (isDestructive) Color(0xFF74140E) else PrimaryBaseShadow
    val capTop = if (isDestructive) Color(0xFFD03930) else PrimaryCapHighlight
    val capBottom = if (isDestructive) Color(0xFFB3261E) else DeepTealPrimary
    val iconTint = if (isDestructive) Color(0xFFFFD8D5) else SageMintAccent

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 2.dp else 8.dp,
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
                .background(
                    Brush.verticalGradient(
                        listOf(
                            capTop.copy(alpha = alphaMod),
                            capBottom.copy(alpha = alphaMod)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.34f),
                            lipColor.copy(alpha = 0.65f)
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
                    tint = iconTint,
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
 * 3D embossed light/cream tactile secondary button where icon accent (#1A946F / #88D398)
 * is strictly distinct from crisp dark/ivory label ink.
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
    val lipColor = if (isDark) Color(0xFF071318) else SecondaryBaseLip
    val capGrad = if (isDark) {
        listOf(Color(0xFF1C3540), Color(0xFF13262E))
    } else {
        listOf(Color.White, SecondaryCapBottom.copy(alpha = 0.80f))
    }
    val resolvedIconTint = iconTint ?: if (isDark) SageMintAccent else EmeraldAccent
    val resolvedTextColor = textColor ?: MaterialTheme.colorScheme.onSurface
    val shape = RoundedCornerShape(14.dp)
    val capShape = RoundedCornerShape(13.dp)
    val alphaMod = if (enabled) 1f else 0.55f

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (!enabled) 0.dp else if (pressed) 1.dp else 5.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(lipColor.copy(alpha = alphaMod)),
        propagateMinConstraints = true
    ) {
        Row(
            modifier = Modifier
                .padding(bottom = 3.dp)
                .offset(y = pressDp.dp)
                .clip(capShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.22f else 0.95f),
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
                    style = MaterialTheme.typography.labelLarge,
                    color = resolvedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3D embossed circular dome button for Play/Pause actions.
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
        targetValue = if (pressed) 1.8f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "orbPress"
    )
    val baseShadow = if (useEmeraldHighlight) Color(0xFF0E5E46) else PrimaryBaseShadow
    val capGrad = if (useEmeraldHighlight) {
        listOf(Color(0xFF28B589), EmeraldAccent)
    } else {
        listOf(PrimaryCapHighlight, DeepTealPrimary)
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (pressed) 3.dp else 8.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(baseShadow)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 2.5.dp)
                .offset(y = pressDp.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(capGrad))
                .border(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.40f),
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
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 128.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, HeroBorderTeal, RoundedCornerShape(22.dp))
    ) {
        Image(
            painter = painterResource(photoRes),
            contentDescription = photoDescription,
            contentScale = ContentScale.Crop,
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
    val fallback = coverDrawableForCategory(categoryId)
    val normalizedUrl = remember(customUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(customUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (normalizedUrl.startsWith("https://") && !loadFailed) Color(0xFFFDFBF7) else MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (normalizedUrl.startsWith("https://") && !loadFailed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(normalizedUrl)
                    .size(Size.ORIGINAL)
                    .crossfade(true)
                    .error(fallback)
                    .placeholder(fallback)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.32f),
                filterQuality = FilterQuality.High,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(fallback),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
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
    val normalizedUrl = remember(photoUrl) { DhammaWebsiteApi.resolveWebsiteMediaUrl(photoUrl) }
    var loadFailed by remember(normalizedUrl) { mutableStateOf(false) }
    var loadSucceeded by remember(normalizedUrl) { mutableStateOf(false) }
    val hasPhoto = normalizedUrl.startsWith("https://") && !loadFailed

    val borderBrush = Brush.linearGradient(
        if (hasPhoto) {
            listOf(
                Color.White.copy(alpha = 0.92f),
                SageMintAccent.copy(alpha = 0.72f)
            )
        } else {
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.48f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            )
        }
    )

    Box(
        modifier = modifier
            .size(size)
            .shadow(elevation = if (hasPhoto) 4.dp else 2.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(
                if (hasPhoto && loadSucceeded) Color(0xFFFDFBF7)
                else MaterialTheme.colorScheme.primaryContainer
            )
            .border(if (hasPhoto) 2.dp else 1.5.dp, borderBrush, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            if (!loadSucceeded) {
                Text(
                    text = getInitials(name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (size.value * 0.30f).sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1
                )
            }
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(normalizedUrl)
                    .size(Size.ORIGINAL)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.35f),
                filterQuality = FilterQuality.High,
                onSuccess = { loadSucceeded = true },
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = getInitials(name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = (size.value * 0.30f).sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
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
                        .background(Color.Black.copy(alpha = if (isActive) 0.52f else 0.30f)),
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = audio.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (playlists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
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
