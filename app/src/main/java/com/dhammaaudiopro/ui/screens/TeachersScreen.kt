package com.dhammaaudiopro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.SayadawSortOption
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.ui.components.AddToPlaylistDialog
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.viewmodel.TeacherDetailUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeachersScreen(
    allSayadaws: List<Teacher>,
    categories: List<DhammaCategory>,
    dirQuery: String,
    dirSort: SayadawSortOption,
    detailState: TeacherDetailUiState,
    favoriteTeacherIds: Set<String>,
    favoriteAudioIds: Set<String>,
    downloadsById: Map<String, DownloadRecord>,
    playlists: List<Playlist>,
    currentAudioId: String?,
    isPlaying: Boolean,
    isSyncing: Boolean,
    bottomPaddingDp: Int,
    onDirQueryChange: (String) -> Unit,
    onDirSortChange: (SayadawSortOption) -> Unit,
    onSelectTeacher: (Teacher) -> Unit,
    onCloseDetail: () -> Unit,
    onRefreshDetail: () -> Unit,
    onDetailQueryChange: (String) -> Unit,
    onDetailCategoryChange: (String) -> Unit,
    onToggleFavoriteTeacher: (Teacher) -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onDownload: (DhammaAudio) -> Unit,
    onCancelDownload: (String) -> Unit,
    onBatchDownload: (List<DhammaAudio>) -> Unit,
    onShareTeacher: (Teacher) -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithAudio: (String, String) -> Unit
) {
    val activeTeacher = detailState.teacher
    if (activeTeacher != null) {
        BackHandler { onCloseDetail() }
        TeacherDetailContent(
            teacher = activeTeacher,
            state = detailState,
            categories = categories,
            isFavoriteTeacher = favoriteTeacherIds.contains(activeTeacher.id),
            favoriteAudioIds = favoriteAudioIds,
            downloadsById = downloadsById,
            playlists = playlists,
            currentAudioId = currentAudioId,
            isPlaying = isPlaying,
            bottomPaddingDp = bottomPaddingDp,
            onBack = onCloseDetail,
            onRefresh = onRefreshDetail,
            onQueryChange = onDetailQueryChange,
            onCategoryChange = onDetailCategoryChange,
            onToggleFavoriteTeacher = { onToggleFavoriteTeacher(activeTeacher) },
            onToggleFavoriteAudio = onToggleFavoriteAudio,
            onPlayAudio = onPlayAudio,
            onDownload = onDownload,
            onCancelDownload = onCancelDownload,
            onBatchDownload = onBatchDownload,
            onShareTeacher = { onShareTeacher(activeTeacher) },
            onAddToPlaylist = onAddToPlaylist,
            onCreatePlaylistWithAudio = onCreatePlaylistWithAudio
        )
        return
    }

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var visibleCount by remember(dirQuery, dirSort) { mutableIntStateOf(36) }

    val filtered = remember(allSayadaws, dirQuery, dirSort) {
        val expanded = BilingualSearchMap.expandSearchQuery(dirQuery)
        val base = if (expanded.normalized.isEmpty()) {
            allSayadaws
        } else {
            allSayadaws.filter { t ->
                val hay = BilingualSearchMap.normalizeNfc("${t.name} ${t.englishSlug}")
                expanded.expandedTokens.any { tok -> tok.length >= 2 && hay.contains(tok) }
            }
        }
        when (dirSort) {
            SayadawSortOption.POPULAR -> base.sortedWith(
                compareByDescending<Teacher> { it.audioCount }.thenBy { it.name }
            )
            SayadawSortOption.PHOTOS -> base.sortedWith(
                compareByDescending<Teacher> { it.photoUrl.isNotBlank() }
                    .thenByDescending { it.audioCount }
                    .thenBy { it.name }
            )
            SayadawSortOption.NAME -> base.sortedBy { it.name.lowercase() }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            PagodaAtmosphereBanner(
                photoRes = R.drawable.bg_mahamuni_pagoda,
                photoDescription = "Mandalay Mahamuni Buddha Temple, Myanmar",
                title = "ဆရာတော်ကြီးများ",
                subtitle = "စုစုပေါင်း ဆရာတော် ${formatNumber(filtered.size)} ပါး"
            ) {
                Box {
                    GlassCard(
                        shape = RoundedCornerShape(14.dp),
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("teachers_sort_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "စီစဉ်ပုံ", modifier = Modifier.size(18.dp))
                            Text(dirSort.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        SayadawSortOption.entries.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label) },
                                onClick = {
                                    sortMenuExpanded = false
                                    onDirSortChange(opt)
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "search") {
            OutlinedTextField(
                value = dirQuery,
                onValueChange = onDirQueryChange,
                placeholder = { Text("ဆရာတော်အမည် ရှာဖွေပါ (မြန်မာ / English)...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (dirQuery.isNotEmpty()) {
                        IconButton(onClick = { onDirQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "ရှင်းရန်")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teachers_search_input")
            )
        }

        if (isSyncing && filtered.isEmpty()) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                GlassCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ကိုက်ညီသော ဆရာတော် မတွေ့ရှိပါ။",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val slice = filtered.take(visibleCount)
            items(slice, key = { it.id }) { teacher ->
                val isFav = favoriteTeacherIds.contains(teacher.id)
                GlassCard(
                    onClick = { onSelectTeacher(teacher) },
                    modifier = Modifier.testTag("teacher_row_${teacher.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TeacherAvatar(
                            name = teacher.name,
                            photoUrl = teacher.photoUrl,
                            size = 52.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (teacher.audioCount > 0) {
                                    "တရားတော် ${formatNumber(teacher.audioCount)} ပုဒ်"
                                } else {
                                    "နှိပ်၍ တရားတော်များ ဖွင့်ကြည့်ပါ"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (teacher.audioCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavoriteTeacher(teacher) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "အကြိုက်ဆုံး ဆရာတော်",
                                tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (slice.size < filtered.size) {
                item(key = "load_more") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedButton(onClick = { visibleCount += 36 }) {
                            Text("နောက်ထပ် ဖော်ပြရန် (${slice.size} / ${formatNumber(filtered.size)})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeacherDetailContent(
    teacher: Teacher,
    state: TeacherDetailUiState,
    categories: List<DhammaCategory>,
    isFavoriteTeacher: Boolean,
    favoriteAudioIds: Set<String>,
    downloadsById: Map<String, DownloadRecord>,
    playlists: List<Playlist>,
    currentAudioId: String?,
    isPlaying: Boolean,
    bottomPaddingDp: Int,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onToggleFavoriteTeacher: () -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onDownload: (DhammaAudio) -> Unit,
    onCancelDownload: (String) -> Unit,
    onBatchDownload: (List<DhammaAudio>) -> Unit,
    onShareTeacher: () -> Unit,
    onAddToPlaylist: (String, String) -> Unit,
    onCreatePlaylistWithAudio: (String, String) -> Unit
) {
    var playlistTargetAudio by remember { mutableStateOf<DhammaAudio?>(null) }

    val filteredAudios = remember(state.allAudios, state.query, state.categoryId) {
        val qNorm = BilingualSearchMap.normalizeNfc(state.query)
        state.allAudios.filter { a ->
            val catOk = state.categoryId == "all" || a.categoryId == state.categoryId
            val qOk = qNorm.isEmpty() ||
                BilingualSearchMap.normalizeNfc(a.title).contains(qNorm) ||
                BilingualSearchMap.normalizeNfc(a.section.orEmpty()).contains(qNorm) ||
                BilingualSearchMap.normalizeNfc(a.categoryName).contains(qNorm)
            catOk && qOk
        }
    }

    val updatedLabel = remember(teacher.lastSyncedAt) {
        if (teacher.lastSyncedAt > 0L) {
            SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(teacher.lastSyncedAt))
        } else ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "back_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.testTag("teacher_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ဆရာတော်စာရင်းသို့ ပြန်သွားရန်")
                }
                IconButton(onClick = onRefresh, enabled = !state.isLoading, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "ပြန်လည်ရယူရန်")
                }
            }
        }

        // Profile Card
        item(key = "profile") {
            GlassCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        TeacherAvatar(
                            name = teacher.name,
                            photoUrl = teacher.photoUrl,
                            size = 76.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(teacher.name, style = MaterialTheme.typography.titleLarge)
                            if (teacher.englishSlug.isNotBlank() && !teacher.name.equals(teacher.englishSlug, true)) {
                                Text(
                                    text = teacher.englishSlug,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val meta = buildString {
                                append("တရားတော် ${formatNumber(state.allAudios.size.coerceAtLeast(teacher.audioCount))} ပုဒ်")
                                if (updatedLabel.isNotBlank()) append(" · $updatedLabel")
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val uriHandler = LocalUriHandler.current
                    val biographyText = remember(teacher.id, teacher.bio, teacher.name, teacher.englishSlug) {
                        teacher.bio.ifBlank {
                            DhammaCatalogConstants.verifiedBioForSayadaw(teacher.name, teacher.englishSlug)
                        }
                    }
                    if (biographyText.isNotBlank()) {
                        Text(
                            text = biographyText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "မူရင်းရင်းမြစ်: ${teacher.sourceName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (teacher.pageUrl.startsWith("https://")) {
                            TextButton(
                                onClick = {
                                    runCatching { uriHandler.openUri(teacher.pageUrl) }
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("မူရင်းစာမျက်နှာ", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "မူရင်းစာမျက်နှာ ဖွင့်ရန်",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (filteredAudios.isNotEmpty()) {
                            Button(
                                onClick = { onPlayAudio(filteredAudios.first(), filteredAudios) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("အားလုံးဖွင့်မည်", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onToggleFavoriteTeacher,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isFavoriteTeacher) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "အကြိုက်ဆုံး",
                                tint = if (isFavoriteTeacher) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = onShareTeacher,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "မျှဝေရန်", modifier = Modifier.size(18.dp))
                        }
                    }

                    if (filteredAudios.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onBatchDownload(filteredAudios.take(20)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            val countLabel = minOf(filteredAudios.size, 20)
                            Text("Offline Download ($countLabel ပုဒ် စီတန်းရန်)")
                        }
                    }
                }
            }
        }

        // In-Sayadaw search
        if (state.allAudios.isNotEmpty()) {
            item(key = "detail_search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("ဤဆရာတော်၏ တရားတော်များထဲတွင် ရှာဖွေပါ...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "ရှင်းရန်")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "detail_cats") {
                val presentCatIds = remember(state.allAudios) {
                    state.allAudios.mapTo(hashSetOf()) { it.categoryId }
                }
                val chips = remember(categories, presentCatIds) {
                    listOf("all" to "အားလုံး (${state.allAudios.size})") +
                        categories.filter { presentCatIds.contains(it.id) }.map { it.id to it.name }
                }
                if (chips.size > 2) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chips, key = { it.first }) { (id, label) ->
                            FilterChip(
                                selected = state.categoryId == id,
                                onClick = { onCategoryChange(id) },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoading && state.allAudios.isEmpty()) {
            item(key = "loading") {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "ဆရာတော်၏ တရားတော်အသံဖိုင်များကို တိုက်ရိုက်ရယူနေပါသည်...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (filteredAudios.isEmpty()) {
            item(key = "empty") {
                GlassCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "တရားတော် အသံဖိုင် မတွေ့ရှိပါ။",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item(key = "audios_card") {
                GlassCard {
                    Column {
                        filteredAudios.forEachIndexed { idx, audio ->
                            AudioTrackRow(
                                audio = audio,
                                isActive = currentAudioId == audio.id,
                                isPlaying = isPlaying,
                                isFavorite = favoriteAudioIds.contains(audio.id),
                                downloadRecord = downloadsById[audio.id],
                                onPlay = { onPlayAudio(audio, filteredAudios) },
                                onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                onDownload = { onDownload(audio) },
                                onCancelDownload = { onCancelDownload(audio.id) },
                                onAddToPlaylist = { playlistTargetAudio = audio }
                            )
                            if (idx < filteredAudios.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    playlistTargetAudio?.let { audio ->
        AddToPlaylistDialog(
            audio = audio,
            playlists = playlists,
            onDismiss = { playlistTargetAudio = null },
            onAddToExisting = { plId -> onAddToPlaylist(plId, audio.id) },
            onCreateAndAdd = { name -> onCreatePlaylistWithAudio(name, audio.id) }
        )
    }
}
