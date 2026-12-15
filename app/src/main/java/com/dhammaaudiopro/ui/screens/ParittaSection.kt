package com.dhammaaudiopro.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.ParittaSuttaDef
import com.dhammaaudiopro.data.model.ParittaVerse
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldContainer
import com.dhammaaudiopro.ui.theme.WarmGoldSoft

enum class ParittaReadingMode(val label: String) {
    BILINGUAL("နှစ်ဘာသာတွဲ"),
    PALI_ONLY("ပါဠိတော်"),
    MYANMAR_ONLY("မြန်မာပြန်")
}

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
    onAddToPlaylist: (DhammaAudio) -> Unit,
    onOpenFullReader: ((ParittaSuttaDef) -> Unit)? = null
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
                            text = "မဟာပရိတ်တော် (၁၁) သုတ်၏ ပါဠိတော်အပြည့်အစုံ၊ မြန်မာပြန်အဓိပ္ပာယ်နှင့် အသံဖိုင်များ",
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

        var inlineMode by remember(sutta.id) { mutableStateOf(ParittaReadingMode.BILINGUAL) }

        val medallionLip = if (isDark) DarkNavyPrimaryLip else PrimaryBaseShadow
        val medallionCap = if (isDark) {
            listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
        } else {
            listOf(PrimaryCapHighlight, DeepTealPrimary)
        }
        val medallionText = if (isDark) WarmGoldSoft else SageMintAccent

        DhammaEmbossedCard(
            shapeRadius = 18.dp,
            highlighted = showText,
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
                            .background(medallionLip)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(bottom = 2.5.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.verticalGradient(medallionCap))
                                .border(
                                    1.dp,
                                    Brush.verticalGradient(
                                        listOf(
                                            (if (isDark) WarmGoldAccent else SageMintAccent).copy(alpha = 0.55f),
                                            medallionLip
                                        )
                                    ),
                                    RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sutta.number.toString(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = medallionText
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sutta.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = sutta.paliName,
                            style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                            color = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary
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
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("paritta_text_btn_${sutta.id}")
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
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (sutta.sourceNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDark) WarmGoldContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) WarmGoldAccent.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                                )
                            ) {
                                Text(
                                    text = sutta.sourceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) WarmGoldSoft else MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        ParittaModeSelectorRow(
                            selected = inlineMode,
                            isDark = isDark,
                            onSelect = { inlineMode = it },
                            onExpandSheet = onOpenFullReader?.let { openFn -> { openFn(sutta) } }
                        )

                        val verses = sutta.verses.ifEmpty {
                            listOf(
                                ParittaVerse(
                                    stanzaNumber = null,
                                    label = sutta.name,
                                    pali = sutta.paliExcerpt,
                                    myanmar = sutta.myanmarText
                                )
                            )
                        }

                        verses.forEach { verse ->
                            ParittaVerseCard(
                                verse = verse,
                                mode = inlineMode,
                                isDark = isDark
                            )
                        }

                        val audioQueue = matched.ifEmpty { fullSetAudios }
                        if (audioQueue.isNotEmpty()) {
                            DhammaRaisedButton(
                                text = if (matched.isNotEmpty()) {
                                    "${sutta.name} အသံဖိုင် ဖွင့်ရန်"
                                } else {
                                    "ပရိတ်ကြီး ၁၁ သုတ် စုစည်းမှု ဖွင့်ရန်"
                                },
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onPlayAudio(audioQueue.first(), audioQueue) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParittaReaderSheet(
    sutta: ParittaSuttaDef,
    matchedAudios: List<DhammaAudio>,
    fullSetAudios: List<DhammaAudio>,
    onDismiss: () -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var mode by remember(sutta.id) { mutableStateOf(ParittaReadingMode.BILINGUAL) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val verses = remember(sutta) {
        sutta.verses.ifEmpty {
            listOf(
                ParittaVerse(
                    stanzaNumber = null,
                    label = sutta.name,
                    pali = sutta.paliExcerpt,
                    myanmar = sutta.myanmarText
                )
            )
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.testTag("paritta_reader_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SacredIconBadge(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    tone = BadgeTone.TEAL,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${sutta.number}. ${sutta.name}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = sutta.paliName,
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .testTag("paritta_reader_close")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "ပိတ်ရန်",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            ParittaModeSelectorRow(
                selected = mode,
                isDark = isDark,
                onSelect = { mode = it },
                onExpandSheet = null
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(min = 240.dp, max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                item(key = "reader_benefit") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDark) WarmGoldContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) WarmGoldAccent.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ရွတ်ဖတ်ပွားများခြင်း အကျိုးကျေးဇူး",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) WarmGoldSoft else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = sutta.benefit,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (sutta.sourceNote.isNotBlank()) {
                                Text(
                                    text = sutta.sourceNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                items(
                    items = verses,
                    key = { v -> "${sutta.id}_${v.stanzaNumber}_${v.label}" }
                ) { verse ->
                    ParittaVerseCard(
                        verse = verse,
                        mode = mode,
                        isDark = isDark
                    )
                }
            }

            val queue = matchedAudios.ifEmpty { fullSetAudios }
            if (queue.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                DhammaRaisedButton(
                    text = if (matchedAudios.isNotEmpty()) {
                        "ပရိတ်တော် ဖွင့်နားထောင်ရန်"
                    } else {
                        "၁၁ သုတ်စုစည်းမှု ဖွင့်နားထောင်ရန်"
                    },
                    icon = Icons.Rounded.PlayArrow,
                    onClick = {
                        onPlayAudio(queue.first(), queue)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun ParittaModeSelectorRow(
    selected: ParittaReadingMode,
    isDark: Boolean,
    onSelect: (ParittaReadingMode) -> Unit,
    onExpandSheet: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ParittaReadingMode.entries.forEach { mode ->
            val isSelected = selected == mode
            val bgColor = when {
                isSelected && isDark -> DarkNavyPrimaryTop
                isSelected -> DeepTealPrimary
                isDark -> ClayMidnightSurface
                else -> MaterialTheme.colorScheme.surface
            }
            val borderColor = when {
                isSelected && isDark -> WarmGoldAccent.copy(alpha = 0.65f)
                isSelected -> DeepTealPrimary
                else -> MaterialTheme.colorScheme.outline
            }
            val txtColor = when {
                isSelected -> Color.White
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(mode) }
                    .testTag("paritta_mode_${mode.name.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = txtColor,
                        maxLines = 1
                    )
                }
            }
        }
        if (onExpandSheet != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) ClayMidnightTop else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isDark) WarmGoldAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onExpandSheet)
                    .testTag("paritta_open_full_reader")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = "စာမျက်နှာအပြည့် ဖတ်ရန်",
                        tint = if (isDark) WarmGoldSoft else DeepTealPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ParittaVerseCard(
    verse: ParittaVerse,
    mode: ParittaReadingMode,
    isDark: Boolean
) {
    val cardBg = if (isDark) ClayMidnightSurface else MaterialTheme.colorScheme.surface
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
    val paliColor = if (isDark) WarmGoldSoft else DeepTealPrimary

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (verse.stanzaNumber != null || verse.label.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (verse.stanzaNumber != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) ClayMidnightLip else MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "ဂါထာ ${verse.stanzaNumber}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) WarmGoldAccent else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (verse.label.isNotBlank()) {
                        Text(
                            text = verse.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            if (mode != ParittaReadingMode.MYANMAR_ONLY) {
                Text(
                    text = verse.pali,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = paliColor
                )
            }

            if (mode == ParittaReadingMode.BILINGUAL) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            if (mode != ParittaReadingMode.PALI_ONLY) {
                Text(
                    text = verse.myanmar,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 23.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
