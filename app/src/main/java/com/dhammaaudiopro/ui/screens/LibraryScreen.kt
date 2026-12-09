package com.dhammaaudiopro.ui.screens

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.ui.components.AddToPlaylistDialog
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.viewmodel.LibraryUiState

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    categories: List<DhammaCategory>,
    searchHistory: List<String>,
    favoriteAudioIds: Set<String>,
    downloadsById: Map<String, DownloadRecord>,
    playlists: List<Playlist>,
    currentAudioId: String?,
    isPlaying: Boolean,
    bottomPaddingDp: Int,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onCategoryChange: (String) -> Unit,
    onSortChange: (AudioSortOption) -> Unit,
    onToggleViewMode: () -> Unit,
    onLoadMore: () -> Unit,
    onIndexMore: () -> Unit,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onToggleFavorite: (DhammaAudio) -> Unit,
    onDownload: (DhammaAudio) -> Unit,
    onCancelDownload: (String) -> Unit,
    onAddToPlaylist: (playlistId: String, audioId: String) -> Unit,
    onCreatePlaylistWithAudio: (name: String, audioId: String) -> Unit,
    onBackToHome: (() -> Unit)? = null
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var playlistTargetAudio by remember { mutableStateOf<DhammaAudio?>(null) }

    val listState = rememberLazyListState()

    val allCategoryChips = remember(categories) {
        buildList {
            add("all" to "အားလုံး")
            DhammaCatalogConstants.HOME_SUTTA_CARDS.forEach { add(it.id to it.name) }
            categories.forEach { add(it.id to it.name) }
        }
    }

    LaunchedEffect(listState, state.categoryId, state.items.size, state.total, state.isLoading) {
        if (state.categoryId == "cat-paritta" || state.items.isEmpty() || state.items.size >= state.total || state.isLoading) {
            return@LaunchedEffect
        }
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to layoutInfo.totalItemsCount
        }.collect { (lastVisible, totalItems) ->
            if (totalItems > 0 && lastVisible >= totalItems - 2 && !state.isLoading && state.items.size < state.total) {
                onLoadMore()
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with authentic Bagan Pagodas Banner + Sort + List/Grid toggle
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (state.categoryId != "all" && onBackToHome != null) {
                    TextButton(
                        onClick = onBackToHome,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        modifier = Modifier.testTag("library_back_to_home")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "ပင်မသို့ ပြန်သွားရန်",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("ပင်မသို့ ပြန်သွားရန်", style = MaterialTheme.typography.labelLarge)
                    }
                }
                val subtitleText = when {
                    state.categoryId == "cat-paritta" -> "မဟာပရိတ်ကြီး ၁၁ သုတ် · ပါဠိနှင့် မြန်မာပြန်"
                    state.sortBy == AudioSortOption.OFFLINE ->
                        "Offline သိမ်းဆည်းထားသော တရားတော် ${formatNumber(state.total)} ပုဒ်"
                    else -> "တရားတော်ပေါင်း ${formatNumber(state.total)} ပုဒ်"
                }
                PagodaAtmosphereBanner(
                    photoRes = R.drawable.bg_bagan_pagodas,
                    photoDescription = "Bagan pagodas in Myanmar",
                    title = "တရားတော်များ",
                    subtitle = subtitleText
                ) {
                    if (state.categoryId != "cat-paritta") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                GlassCard(
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = { sortMenuExpanded = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("library_sort_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "စီစဉ်ပုံ", modifier = Modifier.size(18.dp))
                                        Text(state.sortBy.label.take(8), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                DropdownMenu(
                                    expanded = sortMenuExpanded,
                                    onDismissRequest = { sortMenuExpanded = false }
                                ) {
                                    AudioSortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.label) },
                                            onClick = {
                                                sortMenuExpanded = false
                                                onSortChange(opt)
                                            }
                                        )
                                    }
                                }
                            }

                            AnimatedActionIconTile(
                                onClick = onToggleViewMode,
                                modifier = Modifier.testTag("library_view_toggle")
                            ) {
                                Icon(
                                    imageVector = if (state.isGrid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                                    contentDescription = "မြင်ကွင်းပြောင်းရန်",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search input
        if (state.categoryId != "cat-paritta") {
            item(key = "search") {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("တရားအမည် (သို့) ဆရာတော်အမည် ရှာဖွေပါ (မြန်မာ / English)...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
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
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            onSubmitSearch(state.query)
                            keyboard?.hide()
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            // Topic quick filters
            item(key = "topics") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DhammaCatalogConstants.TOPIC_FILTERS, key = { it.label }) { topic ->
                        val selected = state.query.equals(topic.query, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) onQueryChange("") else onSubmitSearch(topic.query)
                            },
                            label = { Text(topic.label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }

            // Recent search history
            if (searchHistory.isNotEmpty() && state.query.isBlank()) {
                item(key = "history") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("မကြာသေးမီက ရှာဖွေမှုများ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = onClearSearchHistory, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                                Text("ရှင်းရန်", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(searchHistory.take(8), key = { it }) { term ->
                                SuggestionChip(
                                    onClick = { onSubmitSearch(term) },
                                    label = { Text(term, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category pills
        item(key = "cat_pills") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allCategoryChips, key = { it.first }) { (id, label) ->
                    val selected = state.categoryId == id
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryChange(id) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("lib_cat_$id")
                    )
                }
            }
        }

        // Content: Paritta 11 OR Audio List/Grid
        if (state.categoryId == "cat-paritta") {
            item(key = "paritta_section") {
                ParittaSection(
                    fullSetAudios = state.parittaFullSet,
                    bySutta = state.parittaBySutta,
                    loading = state.parittaLoading,
                    currentAudioId = currentAudioId,
                    isPlaying = isPlaying,
                    favoriteAudioIds = favoriteAudioIds,
                    downloadsById = downloadsById,
                    onPlayAudio = onPlayAudio,
                    onToggleFavorite = onToggleFavorite,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onAddToPlaylist = { playlistTargetAudio = it }
                )
            }
        } else if (state.isLoading && state.items.isEmpty()) {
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
        } else if (state.items.isEmpty()) {
            item(key = "empty") {
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (state.sortBy == AudioSortOption.OFFLINE) {
                                "Offline သိမ်းဆည်းထားသော တရားတော် မရှိသေးပါ။"
                            } else {
                                "ကိုက်ညီသော တရားတော် မတွေ့ရှိပါ။"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.sortBy != AudioSortOption.OFFLINE && state.query.isBlank()) {
                            OutlinedButton(onClick = onIndexMore) {
                                Text("ပြန်လည်ရယူရန်")
                            }
                        }
                    }
                }
            }
        } else if (state.isGrid) {
            val rows = state.items.chunked(2)
            items(rows.size, key = { "grid_$it" }) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { audio ->
                        val active = currentAudioId == audio.id
                        GlassCard(
                            onClick = { onPlayAudio(audio, state.items) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(104.dp)
                                ) {
                                    DhammaCoverImage(
                                        categoryId = audio.categoryId,
                                        customUrl = audio.coverUrl,
                                        contentDescription = audio.title,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Icon(
                                        imageVector = if (active && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = androidx.compose.ui.graphics.Color.White,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                            .size(28.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = audio.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.height(40.dp)
                                )
                                Text(
                                    text = audio.teacherName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            item(key = "list_card") {
                GlassCard {
                    Column {
                        state.items.forEachIndexed { idx, audio ->
                            AudioTrackRow(
                                audio = audio,
                                isActive = currentAudioId == audio.id,
                                isPlaying = isPlaying,
                                isFavorite = favoriteAudioIds.contains(audio.id),
                                downloadRecord = downloadsById[audio.id],
                                onPlay = { onPlayAudio(audio, state.items) },
                                onToggleFavorite = { onToggleFavorite(audio) },
                                onDownload = { onDownload(audio) },
                                onCancelDownload = { onCancelDownload(audio.id) },
                                onAddToPlaylist = { playlistTargetAudio = audio }
                            )
                            if (idx < state.items.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }
        }

        // Load More pagination button
        if (state.categoryId != "cat-paritta" && state.items.isNotEmpty() && state.items.size < state.total) {
            item(key = "footer") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !state.isLoading,
                        modifier = Modifier.testTag("library_load_more_button")
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("နောက်ထပ် ဖော်ပြရန် (${formatNumber(state.items.size)} / ${formatNumber(state.total)})")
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
