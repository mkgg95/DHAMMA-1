package com.dhammaaudiopro.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent

fun LazyListScope.parittaSectionItems(
    fullSetAudios: List<DhammaAudio>,
    bySutta: Map<String, List<DhammaAudio>>,
    loading: Boolean,
    openTextId: String?,
    expandedAudioId: String?,
    onToggleOpenText: (String) -> Unit,
    onToggleExpandedAudio: (String) -> Unit,
    currentAudioId: String?,
    isPlaying: Boolean,
    favoriteAudioIds: Set<String>,
    downloadsById: Map<String, DownloadRecord>,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onToggleFavorite: (DhammaAudio) -> Unit,
    onDownload: (DhammaAudio) -> Unit,
    onCancelDownload: (String) -> Unit,
    onAddToPlaylist: (DhammaAudio) -> Unit
) {
    val primaryAudios = DhammaCatalogConstants.PARITTA_11_SUTTAS.mapNotNull { bySutta[it.id]?.firstOrNull() }

    item(key = "paritta_banner", contentType = "paritta_banner") {
        DhammaEmbossedCard(
            shapeRadius = 20.dp,
            modifier = Modifier.padding(bottom = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        tone = BadgeTone.TEAL,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ပရိတ်ကြီး ၁၁ သုတ်",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "မဟာပရိတ်တော် (၁၁) သုတ်၏ ပါဠိတော်အကျဉ်း၊ မြန်မာပြန်အဓိပ္ပာယ်နှင့် အသံဖိုင်များ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val queueToPlay = if (primaryAudios.isNotEmpty()) primaryAudios else fullSetAudios
                if (queueToPlay.isNotEmpty()) {
                    DhammaRaisedButton(
                        text = "အားလုံး ဆက်တိုက်ဖွင့်ရန် (${queueToPlay.size} ပုဒ်)",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { onPlayAudio(queueToPlay.first(), queueToPlay) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (loading) {
        item(key = "paritta_loading", contentType = "loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    items(
        items = DhammaCatalogConstants.PARITTA_11_SUTTAS,
        key = { "sutta_${it.id}" },
        contentType = { "paritta_sutta_card" }
    ) { sutta ->
        val matched = bySutta[sutta.id].orEmpty()
        val showText = openTextId == sutta.id
        val showAudios = expandedAudioId == sutta.id
        val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

        DhammaEmbossedCard(
            shapeRadius = 18.dp,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 3D Tactile Sutta Number Medallion
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(elevation = 4.dp, shape = RoundedCornerShape(12.dp), clip = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PrimaryBaseShadow)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(bottom = 2.5.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.verticalGradient(listOf(PrimaryCapHighlight, DeepTealPrimary)))
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            SageMintAccent.copy(alpha = 0.55f),
                                            PrimaryBaseShadow
                                        )
                                    ),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sutta.number.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = SageMintAccent
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(sutta.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = sutta.paliName,
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = sutta.benefit,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DhammaEmbossedSecondaryButton(
                                onClick = { onToggleOpenText(sutta.id) },
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                text = if (showText) "စာသားပိတ်ရန်" else "ပါဠိ / အဓိပ္ပာယ်",
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            )
                            if (matched.isNotEmpty()) {
                                DhammaEmbossedSecondaryButton(
                                    onClick = { onToggleExpandedAudio(sutta.id) },
                                    icon = if (showAudios) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    text = "အသံဖိုင် ${matched.size} ပုဒ်",
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            } else if (fullSetAudios.isNotEmpty()) {
                                DhammaEmbossedSecondaryButton(
                                    onClick = { onPlayAudio(fullSetAudios.first(), fullSetAudios) },
                                    icon = Icons.Rounded.PlayArrow,
                                    text = "၁၁ သုတ်စုစည်းမှု ဖွင့်ရန်",
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        if (matched.isEmpty() && !loading) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "သီးသန့်ခွဲထုတ်ထားသော အသံဖိုင် မရှိသေးပါ · ပရိတ်ကြီး ၁၁ သုတ် စုစည်းမှုအတွင်း နာယူနိုင်သည်",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showText) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isDark) MaterialTheme.colorScheme.surfaceContainerLowest
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = sutta.paliExcerpt,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = sutta.myanmarText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                AnimatedVisibility(visible = showAudios && matched.isNotEmpty()) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        matched.forEachIndexed { idx, audio ->
                            AudioTrackRow(
                                audio = audio,
                                isActive = currentAudioId == audio.id,
                                isPlaying = isPlaying,
                                isFavorite = favoriteAudioIds.contains(audio.id),
                                downloadRecord = downloadsById[audio.id],
                                onPlay = { onPlayAudio(audio, matched) },
                                onToggleFavorite = { onToggleFavorite(audio) },
                                onDownload = { onDownload(audio) },
                                onCancelDownload = { onCancelDownload(audio.id) },
                                onAddToPlaylist = { onAddToPlaylist(audio) }
                            )
                            if (idx < matched.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (fullSetAudios.isNotEmpty()) {
        item(key = "paritta_fullset_title", contentType = "section_title") {
            Text(
                text = "ပရိတ်တရားတော် အသံဖိုင်များ (${fullSetAudios.size})",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )
        }
        items(
            items = fullSetAudios,
            key = { "paritta_full_${it.id}" },
            contentType = { "audio_row" }
        ) { audio ->
            val active = currentAudioId == audio.id
            DhammaEmbossedCard(
                shapeRadius = 17.dp,
                highlighted = active,
                modifier = Modifier.padding(bottom = 11.dp)
            ) {
                AudioTrackRow(
                    audio = audio,
                    isActive = active,
                    isPlaying = isPlaying,
                    isFavorite = favoriteAudioIds.contains(audio.id),
                    downloadRecord = downloadsById[audio.id],
                    onPlay = { onPlayAudio(audio, fullSetAudios) },
                    onToggleFavorite = { onToggleFavorite(audio) },
                    onDownload = { onDownload(audio) },
                    onCancelDownload = { onCancelDownload(audio.id) },
                    onAddToPlaylist = { onAddToPlaylist(audio) }
                )
            }
        }
    }
}
