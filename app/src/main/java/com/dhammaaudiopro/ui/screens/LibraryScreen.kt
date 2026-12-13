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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.AudioSortOption
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.ui.components.AddToPlaylistDialog
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaPlayOrb
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.coverDrawableForCategory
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

    val activeCategoryLabel = remember(allCategoryChips, state.categoryId) {
        allCategoryChips.firstOrNull { it.first == state.categoryId }?.second ?: "တရားတော်များ"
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

    var openParittaTextId by remember { mutableStateOf<String?>(null) }
    var expandedParittaAudioId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.Top
    ) {
        // Header with authentic Pagoda Banner + Embossed Back / Sort / List-Grid Controls
        item(key = "header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                if (state.categoryId != "all" && onBackToHome != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DhammaEmbossedSecondaryButton(
                            onClick = onBackToHome,
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            text = "ပင်မသို့ ပြန်သွားရန်",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("library_back_to_home")
                        )
                        SacredIconBadge(
                            icon = categoryIconForKey(state.categoryId),
                            tone = BadgeTone.TEAL,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                    }
                }
                val bannerTitle = if (state.categoryId != "all") activeCategoryLabel else "တရားတော်များ"
                val subtitleText = when {
                    state.categoryId == "cat-paritta" -> "မဟာပရိတ်ကြီး ၁၁ သုတ် · ပါဠိနှင့် မြန်မာပြန်"
                    state.sortBy == AudioSortOption.OFFLINE ->
                        "Offline သိမ်းဆည်းထားသော တရားတော် ${formatNumber(state.total)} ပုဒ်"
                    else -> "တရားတော်ပေါင်း ${formatNumber(state.total)} ပုဒ်"
                }
                PagodaAtmosphereBanner(
                    photoRes = coverDrawableForCategory(state.categoryId),
                    photoDescription = "Myanmar sacred pagoda backdrop",
                    title = bannerTitle,
                    subtitle = subtitleText
                ) {
                    if (state.categoryId != "cat-paritta") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                DhammaEmbossedSecondaryButton(
                                    onClick = { sortMenuExpanded = true },
                                    icon = Icons.AutoMirrored.Rounded.Sort,
                                    text = state.sortBy.label.take(8),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("library_sort_button")
                                )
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
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dedicated Category Sanctuary Spotlight Card when a category is opened
        if (state.categoryId != "all" && state.categoryId != "cat-paritta") {
            item(key = "category_spotlight") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SacredIconBadge(
                            icon = categoryIconForKey(state.categoryId),
                            tone = BadgeTone.EMERALD,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeCategoryLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ဤအမျိုးအစားတွင် တရားတော် ${formatNumber(state.total)} ပုဒ် ရှိပါသည်",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (state.items.isNotEmpty()) {
                            DhammaPlayOrb(
                                onClick = { onPlayAudio(state.items.first(), state.items) },
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = "အားလုံးဖွင့်ရန်",
                                size = 42.dp,
                                iconSize = 20.dp,
                                useEmeraldHighlight = true
                            )
                        }
                    }
                }
            }
        }

        // Tactile 3D Search Bar
        if (state.categoryId != "cat-paritta") {
            item(key = "search") {
                DhammaSearchBar(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = "တရားအမည် (သို့) ဆရာတော်အမည် ရှာဖွေပါ (မြန်မာ / English)...",
                    onSubmit = {
                        onSubmitSearch(state.query)
                        keyboard?.hide()
                    },
                    testTag = "library_search_input",
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }

            // Topic quick filters
            item(key = "topics") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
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
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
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
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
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

        // Styled search result count card
        if (state.categoryId != "cat-paritta" && state.query.isNotBlank() && !state.isLoading && state.total > 0) {
            item(key = "search_result_count") {
                DhammaEmbossedCard(
                    shapeRadius = 14.dp,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SacredIconBadge(
                            icon = Icons.Rounded.Search,
                            tone = BadgeTone.CREAM_MINT,
                            size = 30.dp,
                            iconSize = 15.dp
                        )
                        Text(
                            text = "ရှာဖွေမှုရလဒ် - ${formatNumber(state.total)} ပုဒ်",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("library_search_result_count")
                        )
                    }
                }
            }
        }

        // Content: Paritta 11 OR Audio List/Grid
        if (state.categoryId == "cat-paritta") {
            parittaSectionItems(
                fullSetAudios = state.parittaFullSet,
                bySutta = state.parittaBySutta,
                loading = state.parittaLoading,
                openTextId = openParittaTextId,
                expandedAudioId = expandedParittaAudioId,
                onToggleOpenText = { id -> openParittaTextId = if (openParittaTextId == id) null else id },
                onToggleExpandedAudio = { id -> expandedParittaAudioId = if (expandedParittaAudioId == id) null else id },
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
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when {
                                state.query.isNotBlank() -> "ရှာဖွေမှုရလဒ်မရှိပါ"
                                state.sortBy == AudioSortOption.OFFLINE ->
                                    "Offline သိမ်းဆည်းထားသော တရားတော် မရှိသေးပါ။"
                                else -> "ကိုက်ညီသော တရားတော် မတွေ့ရှိပါ။"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.sortBy != AudioSortOption.OFFLINE && state.query.isBlank()) {
                            DhammaEmbossedSecondaryButton(
                                text = "ပြန်လည်ရယူရန်",
                                onClick = onIndexMore
                            )
                        }
                    }
                }
            }
        } else if (state.isGrid) {
            val rows = state.items.chunked(2)
            items(
                count = rows.size,
                key = { rowIdx -> "grid_${rows[rowIdx].first().id}" },
                contentType = { "audio_grid_row" }
            ) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { audio ->
                        val active = currentAudioId == audio.id
                        DhammaEmbossedCard(
                            shapeRadius = 18.dp,
                            highlighted = active,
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
                                    DhammaPlayOrb(
                                        onClick = { onPlayAudio(audio, state.items) },
                                        icon = if (active && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (active && isPlaying) "ခေတ္တရပ်ရန်" else "ဖွင့်ရန်",
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                        useEmeraldHighlight = active,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = audio.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                    ),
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
            items(
                items = state.items,
                key = { "audio_${it.id}" },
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
                        onPlay = { onPlayAudio(audio, state.items) },
                        onToggleFavorite = { onToggleFavorite(audio) },
                        onDownload = { onDownload(audio) },
                        onCancelDownload = { onCancelDownload(audio.id) },
                        onAddToPlaylist = { playlistTargetAudio = audio }
                    )
                }
            }
        }

        // Load More pagination button
        if (state.categoryId != "cat-paritta" && state.items.isNotEmpty() && state.items.size < state.total) {
            item(key = "footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DhammaEmbossedSecondaryButton(
                        onClick = onLoadMore,
                        enabled = !state.isLoading,
                        text = if (state.isLoading) "ရယူနေသည်..." else "နောက်ထပ် ဖော်ပြရန် (${formatNumber(state.items.size)} / ${formatNumber(state.total)})",
                        modifier = Modifier.testTag("library_load_more_button")
                    )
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

