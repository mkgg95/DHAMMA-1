package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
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
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.ParittaSuttaDef
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.ui.components.AddToPlaylistDialog
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedFilterPill
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaPlayOrb
import com.dhammaaudiopro.ui.components.DhammaScrollToTopButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.PdfMediaCard
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.VideoMediaCard
import com.dhammaaudiopro.ui.components.categoryIconForKey
import com.dhammaaudiopro.ui.components.coverDrawableForCategory
import com.dhammaaudiopro.ui.components.dhammaSmoothRowCard
import com.dhammaaudiopro.ui.components.dhammaSmoothScrollCard
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.viewmodel.LibraryUiState

private data class MatchedSearchCategory(
    val id: String,
    val name: String,
    val subtitle: String
)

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
    onPauseDownload: (String) -> Unit = {},
    onCancelDownload: (String) -> Unit,
    onAddToPlaylist: (playlistId: String, audioId: String) -> Unit,
    onCreatePlaylistWithAudio: (name: String, audioId: String) -> Unit,
    onBackToHome: (() -> Unit)? = null,
    allSayadaws: List<Teacher> = emptyList(),
    onSelectTeacher: (Teacher) -> Unit = {},
    stats: LibraryStats = LibraryStats(),
    onMediaTypeChange: (DhammaMediaType) -> Unit = {},
    audioListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    videoListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    pdfListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var playlistTargetAudio by remember { mutableStateOf<DhammaAudio?>(null) }

    val listState = when (state.mediaType) {
        DhammaMediaType.AUDIO -> audioListState
        DhammaMediaType.VIDEO -> videoListState
        DhammaMediaType.PDF -> pdfListState
    }
    val topicsRowState = rememberLazyListState()
    val historyRowState = rememberLazyListState()
    val catPillsRowState = rememberLazyListState()
    val matchedCatRowState = rememberLazyListState()
    val matchedTeacherRowState = rememberLazyListState()

    val isAudioMode = state.mediaType == DhammaMediaType.AUDIO
    val isVideoMode = state.mediaType == DhammaMediaType.VIDEO
    val isPdfMode = state.mediaType == DhammaMediaType.PDF
    val scopedItems = remember(state.items, state.mediaType) {
        state.items.filter { it.mediaType == state.mediaType }
    }
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 3 }
    }
    val unitWord = when (state.mediaType) {
        DhammaMediaType.AUDIO -> "ပုဒ်"
        DhammaMediaType.VIDEO -> "ခု"
        DhammaMediaType.PDF -> "အုပ်"
    }

    val allCategoryChips = remember(categories, state.mediaType) {
        buildList {
            add("all" to "အားလုံး")
            if (state.mediaType == DhammaMediaType.AUDIO) {
                DhammaCatalogConstants.HOME_SUTTA_CARDS.forEach { add(it.id to it.name) }
                categories.forEach { add(it.id to it.name) }
            } else {
                categories.filter { it.audioCount > 0 }.forEach { add(it.id to it.name) }
            }
        }
    }

    val activeCategoryLabel = remember(allCategoryChips, state.categoryId, state.mediaType) {
        allCategoryChips.firstOrNull { it.first == state.categoryId }?.second ?: when (state.mediaType) {
            DhammaMediaType.AUDIO -> "တရားတော်များ"
            DhammaMediaType.VIDEO -> "ဗီဒီယိုတရားတော်များ"
            DhammaMediaType.PDF -> "တရားစာပေ"
        }
    }

    val matchedCategories = remember(state.query, categories, state.mediaType) {
        val clean = state.query.trim()
        if (clean.isEmpty()) {
            emptyList()
        } else {
            val expanded = BilingualSearchMap.expandSearchQuery(clean)
            buildList {
                if (state.mediaType == DhammaMediaType.AUDIO) {
                    DhammaCatalogConstants.HOME_SUTTA_CARDS.forEach { s ->
                        val hay = BilingualSearchMap.normalizeForSearch("${s.name} ${s.slug} ${s.subtitle} ${s.keyword}")
                        if (BilingualSearchMap.matchesNormalized(expanded, hay, BilingualSearchMap.compactForSearch(hay))) {
                            add(MatchedSearchCategory(s.id, s.name, s.subtitle))
                        }
                    }
                }
                val catSource = if (state.mediaType == DhammaMediaType.AUDIO) {
                    categories
                } else {
                    categories.filter { it.audioCount > 0 }
                }
                catSource.forEach { c ->
                    val hay = BilingualSearchMap.normalizeForSearch("${c.name} ${c.slug} ${c.description}")
                    if (BilingualSearchMap.matchesNormalized(expanded, hay, BilingualSearchMap.compactForSearch(hay))) {
                        add(
                            MatchedSearchCategory(
                                id = c.id,
                                name = c.name,
                                subtitle = if (c.audioCount > 0) "${formatNumber(c.audioCount)} $unitWord" else "တရားအမျိုးအစား"
                            )
                        )
                    }
                }
            }
        }
    }

    val matchedTeachers = remember(state.query, allSayadaws, isAudioMode) {
        val clean = state.query.trim()
        if (!isAudioMode || clean.isEmpty()) {
            emptyList()
        } else {
            val expanded = BilingualSearchMap.expandSearchQuery(clean)
            allSayadaws.asSequence()
                .filter { t ->
                    val hay = BilingualSearchMap.normalizeForSearch("${t.name} ${t.englishSlug} ${t.bio}")
                    BilingualSearchMap.matchesNormalized(expanded, hay, BilingualSearchMap.compactForSearch(hay))
                }
                .sortedByDescending { it.audioCount }
                .take(10)
                .toList()
        }
    }

    LaunchedEffect(listState, state.mediaType, state.categoryId, state.items.size, state.total, state.isLoading) {
        if ((isAudioMode && state.categoryId == "cat-paritta") ||
            state.items.isEmpty() ||
            state.items.size >= state.total ||
            state.isLoading
        ) {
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
    var readerParittaSutta by remember { mutableStateOf<ParittaSuttaDef?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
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
                val bannerTitle = when {
                    state.categoryId != "all" -> activeCategoryLabel
                    isVideoMode -> "ဗီဒီယိုတရားတော်များ"
                    isPdfMode -> "တရားစာပေ"
                    else -> "တရားတော်များ"
                }
                val subtitleText = when {
                    isAudioMode && state.categoryId == "cat-paritta" -> "မဟာပရိတ်ကြီး ၁၁ သုတ် · ပါဠိနှင့် မြန်မာပြန်"
                    state.sortBy == AudioSortOption.OFFLINE && isVideoMode ->
                        "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော ဗီဒီယို ${formatNumber(state.total)} ခု"
                    state.sortBy == AudioSortOption.OFFLINE && isPdfMode ->
                        "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော တရားစာပေ ${formatNumber(state.total)} အုပ်"
                    state.sortBy == AudioSortOption.OFFLINE ->
                        "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော တရားတော် ${formatNumber(state.total)} ပုဒ်"
                    isVideoMode -> "ဗီဒီယိုတရားတော်ပေါင်း ${formatNumber(state.total)} ခု"
                    isPdfMode -> "တရားစာပေပေါင်း ${formatNumber(state.total)} အုပ်"
                    else -> "တရားတော်ပေါင်း ${formatNumber(state.total)} ပုဒ်"
                }
                PagodaAtmosphereBanner(
                    photoRes = coverDrawableForCategory(state.categoryId),
                    photoDescription = "Myanmar sacred pagoda backdrop",
                    title = bannerTitle,
                    subtitle = subtitleText
                ) {
                    if (!(isAudioMode && state.categoryId == "cat-paritta")) {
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

        // 3-Tab Media Type Switcher (တရားအသံ | ဗီဒီယို | တရားစာပေ)
        item(key = "media_type_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val audioLabel = if (stats.totalAudios > 0) "တရားအသံ (${formatNumber(stats.totalAudios)})" else "တရားအသံ"
                val videoLabel = if (stats.totalVideos > 0) "ဗီဒီယို (${formatNumber(stats.totalVideos)})" else "ဗီဒီယို"
                val pdfLabel = if (stats.totalPdfs > 0) "တရားစာပေ (${formatNumber(stats.totalPdfs)})" else "တရားစာပေ"
                DhammaEmbossedFilterPill(
                    label = audioLabel,
                    selected = isAudioMode,
                    onClick = { onMediaTypeChange(DhammaMediaType.AUDIO) },
                    horizontalPadding = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_tab_audio")
                )
                DhammaEmbossedFilterPill(
                    label = videoLabel,
                    selected = isVideoMode,
                    onClick = { onMediaTypeChange(DhammaMediaType.VIDEO) },
                    horizontalPadding = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_tab_video")
                )
                DhammaEmbossedFilterPill(
                    label = pdfLabel,
                    selected = isPdfMode,
                    onClick = { onMediaTypeChange(DhammaMediaType.PDF) },
                    horizontalPadding = 6.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("media_tab_pdf")
                )
            }
        }

        // Tactile 3D Universal Search Bar right under media tabs
        item(key = "search") {
            DhammaSearchBar(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = when (state.mediaType) {
                    DhammaMediaType.VIDEO -> "ဗီဒီယိုတရား · ဆရာတော် · အမည် ရှာဖွေပါ..."
                    DhammaMediaType.PDF -> "တရားစာပေ · ဆရာတော် · အမည် ရှာဖွေပါ..."
                    DhammaMediaType.AUDIO -> "အမျိုးအစားအားလုံး · ဆရာတော် · တရားအမည် ရှာဖွေပါ..."
                },
                onSubmit = {
                    onSubmitSearch(state.query)
                    keyboard?.hide()
                },
                testTag = "library_search_input",
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        // Dedicated Category Sanctuary Spotlight Card when a category is opened
        if (state.categoryId != "all" && !(isAudioMode && state.categoryId == "cat-paritta")) {
            item(key = "category_spotlight") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier
                        .dhammaSmoothScrollCard(listState, "category_spotlight")
                        .padding(bottom = 14.dp)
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
                                text = "ဤအမျိုးအစားတွင် ${formatNumber(state.total)} $unitWord ရှိပါသည်",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (scopedItems.isNotEmpty()) {
                            DhammaPlayOrb(
                                onClick = { onPlayAudio(scopedItems.first(), scopedItems) },
                                icon = Icons.Rounded.PlayArrow,
                                contentDescription = "ဖွင့်ရန်",
                                size = 42.dp,
                                iconSize = 20.dp,
                                useEmeraldHighlight = true
                            )
                        }
                    }
                }
            }
        }

        if (!(isAudioMode && state.categoryId == "cat-paritta")) {

            // Topic quick filters
            item(key = "topics") {
                LazyRow(
                    state = topicsRowState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = topicsRowState),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    items(DhammaCatalogConstants.TOPIC_FILTERS, key = { it.label }) { topic ->
                        val selected = state.query.equals(topic.query, ignoreCase = true)
                        DhammaEmbossedFilterPill(
                            label = topic.label,
                            selected = selected,
                            onClick = {
                                if (selected) onQueryChange("") else onSubmitSearch(topic.query)
                            }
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
                        LazyRow(
                            state = historyRowState,
                            flingBehavior = rememberSnapFlingBehavior(lazyListState = historyRowState),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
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
                state = catPillsRowState,
                flingBehavior = rememberSnapFlingBehavior(lazyListState = catPillsRowState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 14.dp)
            ) {
                items(allCategoryChips, key = { it.first }) { (id, label) ->
                    val selected = state.categoryId == id
                    DhammaEmbossedFilterPill(
                        label = label,
                        selected = selected,
                        onClick = { onCategoryChange(id) },
                        modifier = Modifier.testTag("lib_cat_$id")
                    )
                }
            }
        }

        // Styled search result count card
        if (!(isAudioMode && state.categoryId == "cat-paritta") && state.query.isNotBlank() && !state.isLoading && state.total > 0) {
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
                            text = "ရှာဖွေမှုရလဒ် - ${formatNumber(state.total)} $unitWord",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("library_search_result_count")
                        )
                    }
                }
            }
        }

        // Matching Categories across all 13 Dhamma categories during search
        if (state.query.isNotBlank() && matchedCategories.isNotEmpty()) {
            item(key = "search_matched_categories") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Text(
                        text = "ကိုက်ညီသော တရားအမျိုးအစားများ (${matchedCategories.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(
                        state = matchedCatRowState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = matchedCatRowState),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(matchedCategories, key = { "srch_cat_${it.id}" }) { cat ->
                            DhammaEmbossedCard(
                                shapeRadius = 16.dp,
                                onClick = {
                                    onQueryChange("")
                                    onCategoryChange(cat.id)
                                },
                                modifier = Modifier
                                    .dhammaSmoothRowCard(matchedCatRowState, "srch_cat_${cat.id}")
                                    .testTag("search_result_cat_${cat.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SacredIconBadge(
                                        icon = categoryIconForKey(cat.id),
                                        tone = BadgeTone.TEAL,
                                        size = 34.dp,
                                        iconSize = 17.dp
                                    )
                                    Column {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = cat.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Matching Sayadaws during search
        if (state.query.isNotBlank() && matchedTeachers.isNotEmpty()) {
            item(key = "search_matched_teachers") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Text(
                        text = "ကိုက်ညီသော ဆရာတော်ကြီးများ (${matchedTeachers.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(
                        state = matchedTeacherRowState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = matchedTeacherRowState),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(matchedTeachers, key = { "srch_t_${it.id}" }) { teacher ->
                            DhammaEmbossedCard(
                                shapeRadius = 16.dp,
                                onClick = { onSelectTeacher(teacher) },
                                modifier = Modifier
                                    .dhammaSmoothRowCard(matchedTeacherRowState, "srch_t_${teacher.id}")
                                    .testTag("search_result_teacher_${teacher.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TeacherAvatar(
                                        name = teacher.name,
                                        photoUrl = teacher.photoUrl,
                                        size = 38.dp
                                    )
                                    Column {
                                        Text(
                                            text = teacher.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(min = 120.dp, max = 210.dp)
                                        )
                                        Text(
                                            text = "${formatNumber(teacher.audioCount)} ပုဒ်",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Content: Paritta 11 (Audio only) OR Media List/Grid (AUDIO / VIDEO / PDF)
        if (isAudioMode && state.categoryId == "cat-paritta") {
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
                onAddToPlaylist = { playlistTargetAudio = it },
                onOpenFullReader = { readerParittaSutta = it }
            )
        } else if (state.isLoading && scopedItems.isEmpty()) {
            item(key = "loading") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = when {
                                isVideoMode -> "ဗီဒီယို တရားတော်များ ပြင်ဆင်နေပါသည်..."
                                isPdfMode -> "တရားစာပေများ ပြင်ဆင်နေပါသည်..."
                                else -> "တရားတော်များ ပြင်ဆင်နေပါသည်..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (state.errorMessage != null && scopedItems.isEmpty()) {
            item(key = "error") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .testTag("library_error_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SacredIconBadge(
                            icon = Icons.Rounded.Refresh,
                            tone = BadgeTone.SUNSET_GRADIENT,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        DhammaEmbossedSecondaryButton(
                            text = "ပြန်ကြိုးစားမည်",
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                if (state.query.isNotBlank()) onSubmitSearch(state.query)
                                else onIndexMore()
                            },
                            modifier = Modifier.testTag("library_retry_button")
                        )
                    }
                }
            }
        } else if (scopedItems.isEmpty() && matchedCategories.isEmpty() && matchedTeachers.isEmpty()) {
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
                                state.sortBy == AudioSortOption.OFFLINE && isVideoMode ->
                                    "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော ဗီဒီယို မရှိသေးပါ။"
                                state.sortBy == AudioSortOption.OFFLINE && isPdfMode ->
                                    "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော တရားစာပေ မရှိသေးပါ။"
                                state.sortBy == AudioSortOption.OFFLINE ->
                                    "အော့ဖ်လိုင်း သိမ်းဆည်းထားသော တရားတော် မရှိသေးပါ။"
                                isVideoMode -> "ဗီဒီယိုတရားတော် မတွေ့ရှိပါ။ အင်တာနက်ဖွင့်၍ ပြန်လည်ရယူနိုင်ပါသည်။"
                                isPdfMode -> "တရားစာပေ မတွေ့ရှိပါ။ အင်တာနက်ဖွင့်၍ ပြန်လည်ရယူနိုင်ပါသည်။"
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
            val rows = scopedItems.chunked(2)
            items(
                count = rows.size,
                key = { rowIdx -> "grid_${state.mediaType.name}_${rows[rowIdx].first().id}" },
                contentType = { "media_grid_row" }
            ) { rowIdx ->
                val pair = rows[rowIdx]
                val rowKey = "grid_${state.mediaType.name}_${pair.first().id}"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .dhammaSmoothScrollCard(listState, rowKey)
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { audio ->
                        val active = isAudioMode && currentAudioId == audio.id
                        DhammaEmbossedCard(
                            shapeRadius = 18.dp,
                            highlighted = active,
                            onClick = { onPlayAudio(audio, scopedItems) },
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
                                        onClick = { onPlayAudio(audio, scopedItems) },
                                        icon = if (active && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = when {
                                            isPdfMode -> "စာအုပ် ဖတ်ရန်"
                                            isVideoMode -> "ဗီဒီယို ဖွင့်ရန်"
                                            active && isPlaying -> "ခေတ္တရပ်ရန်"
                                            else -> "ဖွင့်ရန်"
                                        },
                                        size = 34.dp,
                                        iconSize = 17.dp,
                                        useEmeraldHighlight = active || !isAudioMode,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    minLines = 2,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = audio.teacherName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val metaLine = when {
                                    isPdfMode && audio.pageCount > 0 -> "${formatNumber(audio.pageCount)} မျက်နှာ"
                                    audio.fileSizeBytes > 0L -> formatBytes(audio.fileSizeBytes)
                                    else -> ""
                                }
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(
                items = scopedItems,
                key = { "${state.mediaType.name}_${it.id}" },
                contentType = { state.mediaType.name }
            ) { item ->
                val itemKey = "${state.mediaType.name}_${item.id}"
                val active = isAudioMode && currentAudioId == item.id
                DhammaEmbossedCard(
                    shapeRadius = 17.dp,
                    highlighted = active,
                    modifier = Modifier
                        .dhammaSmoothScrollCard(listState, itemKey)
                        .padding(bottom = 11.dp)
                ) {
                    when (state.mediaType) {
                        DhammaMediaType.VIDEO -> VideoMediaCard(
                            item = item,
                            isFavorite = favoriteAudioIds.contains(item.id),
                            downloadRecord = downloadsById[item.id],
                            onOpen = { onPlayAudio(item, scopedItems) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onDownload = { onDownload(item) },
                            onPauseDownload = { onPauseDownload(item.id) },
                            onCancelDownload = { onCancelDownload(item.id) }
                        )
                        DhammaMediaType.PDF -> PdfMediaCard(
                            item = item,
                            isFavorite = favoriteAudioIds.contains(item.id),
                            downloadRecord = downloadsById[item.id],
                            onOpen = { onPlayAudio(item, scopedItems) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onDownload = { onDownload(item) },
                            onPauseDownload = { onPauseDownload(item.id) },
                            onCancelDownload = { onCancelDownload(item.id) }
                        )
                        DhammaMediaType.AUDIO -> AudioTrackRow(
                            audio = item,
                            isActive = active,
                            isPlaying = isPlaying,
                            isFavorite = favoriteAudioIds.contains(item.id),
                            downloadRecord = downloadsById[item.id],
                            onPlay = { onPlayAudio(item, scopedItems) },
                            onToggleFavorite = { onToggleFavorite(item) },
                            onDownload = { onDownload(item) },
                            onCancelDownload = { onCancelDownload(item.id) },
                            onAddToPlaylist = { playlistTargetAudio = item }
                        )
                    }
                }
            }
        }

        // Load More pagination button
        if (!(isAudioMode && state.categoryId == "cat-paritta") && scopedItems.isNotEmpty() && scopedItems.size < state.total) {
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
                        text = if (state.isLoading) "ရယူနေသည်..." else "နောက်ထပ် ဖော်ပြရန် (${formatNumber(scopedItems.size)} / ${formatNumber(state.total)})",
                        modifier = Modifier.testTag("library_load_more_button")
                    )
                }
            }
        }
    }

    DhammaScrollToTopButton(
        visible = showScrollToTop,
        onClick = {
            scope.launch {
                if (listState.firstVisibleItemIndex > 12) {
                    listState.scrollToItem(0)
                } else {
                    listState.animateScrollToItem(0)
                }
            }
        },
        testTag = "library_scroll_to_top",
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = (bottomPaddingDp + 16).dp)
    )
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

    readerParittaSutta?.let { sutta ->
        ParittaReaderSheet(
            sutta = sutta,
            matchedAudios = state.parittaBySutta[sutta.id].orEmpty(),
            fullSetAudios = state.parittaFullSet,
            onDismiss = { readerParittaSutta = null },
            onPlayAudio = onPlayAudio
        )
    }
}

