package com.dhammaaudiopro.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.GlassCard

@Composable
fun ParittaSection(
    fullSetAudios: List<DhammaAudio>,
    bySutta: Map<String, List<DhammaAudio>>,
    loading: Boolean,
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
    var openTextId by remember { mutableStateOf<String?>(null) }
    var expandedAudioId by remember { mutableStateOf<String?>(null) }

    val primaryAudios = remember(bySutta) {
        DhammaCatalogConstants.PARITTA_11_SUTTAS.mapNotNull { bySutta[it.id]?.firstOrNull() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Banner summary card
        GlassCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "ပရိတ်ကြီး ၁၁ သုတ်",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "မဟာပရိတ်တော် (၁၁) သုတ်၏ ပါဠိတော်အကျဉ်း၊ မြန်မာပြန်အဓိပ္ပာယ်နှင့် ရရှိနိုင်သော အသံဖိုင်များ",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val queueToPlay = if (primaryAudios.isNotEmpty()) primaryAudios else fullSetAudios
                if (queueToPlay.isNotEmpty()) {
                    DhammaRaisedButton(
                        text = "အားလုံး ဆက်တိုက်ဖွင့်ရန် (${queueToPlay.size} ပုဒ်)",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = { onPlayAudio(queueToPlay.first(), queueToPlay) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
                    )
                }
            }
        }

        if (loading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        // All 11 Suttas
        DhammaCatalogConstants.PARITTA_11_SUTTAS.forEach { sutta ->
            val matched = bySutta[sutta.id].orEmpty()
            val showText = openTextId == sutta.id
            val showAudios = expandedAudioId == sutta.id

            GlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sutta.number.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sutta.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = sutta.paliName,
                                style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = sutta.benefit,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    onClick = { openTextId = if (showText) null else sutta.id },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (showText) "စာသားပိတ်ရန်" else "ပါဠိ / အဓိပ္ပာယ်",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (matched.isNotEmpty()) {
                                    TextButton(
                                        onClick = { expandedAudioId = if (showAudios) null else sutta.id },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "အသံဖိုင် ${matched.size} ပုဒ်",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Icon(
                                            imageVector = if (showAudios) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showText) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sutta.paliExcerpt,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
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
            Spacer(Modifier.height(4.dp))
            Text("ပရိတ်တရားတော် အသံဖိုင်များ (${fullSetAudios.size})", style = MaterialTheme.typography.titleMedium)
            GlassCard {
                Column {
                    fullSetAudios.forEachIndexed { idx, audio ->
                        AudioTrackRow(
                            audio = audio,
                            isActive = currentAudioId == audio.id,
                            isPlaying = isPlaying,
                            isFavorite = favoriteAudioIds.contains(audio.id),
                            downloadRecord = downloadsById[audio.id],
                            onPlay = { onPlayAudio(audio, fullSetAudios) },
                            onToggleFavorite = { onToggleFavorite(audio) },
                            onDownload = { onDownload(audio) },
                            onCancelDownload = { onCancelDownload(audio.id) },
                            onAddToPlaylist = { onAddToPlaylist(audio) }
                        )
                        if (idx < fullSetAudios.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}
