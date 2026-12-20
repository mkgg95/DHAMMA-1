package com.dhammaaudiopro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudio.kmpzqx.R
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
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedFilterPill
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaMiniOrbArrow
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaScrollToTopButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.dhammaSmoothScrollCard
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.theme.DangerCrimson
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
    onCreatePlaylistWithAudio: (String, String) -> Unit,
    dirListState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val activeTeacher = detailState.teacher
    BackHandler(enabled = activeTeacher != null) { onCloseDetail() }

    AnimatedContent(
        targetState = activeTeacher,
        contentKey = { it?.id ?: "teachers_directory" },
        transitionSpec = {
            val enteringDetail = targetState != null
            val enter = slideInHorizontally(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth ->
                    if (enteringDetail) fullWidth / 10 else -fullWidth / 10
                }
            ) + fadeIn(animationSpec = tween(durationMillis = 200))
            val exit = slideOutHorizontally(
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth ->
                    if (enteringDetail) -fullWidth / 12 else fullWidth / 12
                }
            ) + fadeOut(animationSpec = tween(durationMillis = 150))
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = "teacherScreenTransition"
    ) { selectedTeacher ->
        if (selectedTeacher != null) {
            TeacherDetailContent(
                teacher = selectedTeacher,
                state = detailState,
                categories = categories,
                isFavoriteTeacher = favoriteTeacherIds.contains(selectedTeacher.id),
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
                onToggleFavoriteTeacher = { onToggleFavoriteTeacher(selectedTeacher) },
                onToggleFavoriteAudio = onToggleFavoriteAudio,
                onPlayAudio = onPlayAudio,
                onDownload = onDownload,
                onCancelDownload = onCancelDownload,
                onBatchDownload = onBatchDownload,
                onShareTeacher = { onShareTeacher(selectedTeacher) },
                onAddToPlaylist = onAddToPlaylist,
                onCreatePlaylistWithAudio = onCreatePlaylistWithAudio
            )
        } else {
            var sortMenuExpanded by remember { mutableStateOf(false) }
            var visibleCount by remember(dirQuery, dirSort) { mutableIntStateOf(36) }
            val dirScope = rememberCoroutineScope()
            val showDirScrollToTop by remember {
                derivedStateOf { dirListState.firstVisibleItemIndex >= 3 }
            }

            val normalizedSayadaws = remember(allSayadaws) {
                allSayadaws.map { t ->
                    val hay = BilingualSearchMap.normalizeForSearch("${t.name} ${t.englishSlug} ${t.bio}")
                    Triple(t, hay, BilingualSearchMap.compactForSearch(hay))
                }
            }

            val filtered = remember(normalizedSayadaws, dirQuery, dirSort) {
                val expanded = BilingualSearchMap.expandSearchQuery(dirQuery)
                val base = if (expanded.normalized.isEmpty()) {
                    normalizedSayadaws.map { it.first }
                } else {
                    normalizedSayadaws.mapNotNull { (t, hay, hayCompact) ->
                        if (BilingualSearchMap.matchesNormalized(expanded, hay, hayCompact)) t else null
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

            Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = dirListState,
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
                    DhammaEmbossedSecondaryButton(
                        onClick = { sortMenuExpanded = true },
                        icon = Icons.AutoMirrored.Rounded.Sort,
                        text = dirSort.label,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("teachers_sort_button")
                    )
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
            DhammaSearchBar(
                value = dirQuery,
                onValueChange = onDirQueryChange,
                placeholder = "ဆရာတော်အမည် ရှာဖွေပါ...",
                testTag = "teachers_search_input"
            )
        }

        if (isSyncing && filtered.isEmpty()) {
            item(key = "loading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "ဆရာတော်ကြီးများ စာရင်း ပြင်ဆင်နေပါသည်...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (filtered.isEmpty()) {
            item(key = "empty") {
                DhammaEmbossedCard(shapeRadius = 18.dp) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (dirQuery.isNotBlank()) "ရှာဖွေမှုရလဒ်မရှိပါ" else "ကိုက်ညီသော ဆရာတော် မတွေ့ရှိပါ။",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            if (dirQuery.isNotBlank()) {
                item(key = "dir_search_count") {
                    DhammaEmbossedCard(shapeRadius = 14.dp) {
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
                                text = "ရှာဖွေမှုရလဒ် - ${formatNumber(filtered.size)} ပါး",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("teachers_search_result_count")
                            )
                        }
                    }
                }
            }
            val slice = filtered.take(visibleCount)
            items(
                items = slice,
                key = { it.id },
                contentType = { "teacher_dir_row" }
            ) { teacher ->
                val isFav = favoriteTeacherIds.contains(teacher.id)
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    onClick = { onSelectTeacher(teacher) },
                    modifier = Modifier
                        .dhammaSmoothScrollCard(dirListState, teacher.id)
                        .testTag("teacher_row_${teacher.id}")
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
                            size = 64.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.name,
                                style = MaterialTheme.typography.titleSmall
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
                        DhammaMiniOrbArrow(
                            icon = Icons.Rounded.ChevronRight,
                            size = 28.dp,
                            iconSize = 16.dp
                        )
                    }
                }
            }

            if (slice.size < filtered.size) {
                item(key = "load_more") {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        DhammaEmbossedSecondaryButton(
                            onClick = { visibleCount += 36 },
                            text = "နောက်ထပ် ဖော်ပြရန် (${slice.size} / ${formatNumber(filtered.size)})"
                        )
                    }
                }
            }
        }
            }
            DhammaScrollToTopButton(
                visible = showDirScrollToTop,
                onClick = {
                    dirScope.launch {
                        if (dirListState.firstVisibleItemIndex > 12) {
                            dirListState.scrollToItem(0)
                        } else {
                            dirListState.animateScrollToItem(0)
                        }
                    }
                },
                testTag = "teachers_scroll_to_top",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = (bottomPaddingDp + 16).dp)
            )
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

    val normalizedDetailAudios = remember(state.allAudios) {
        state.allAudios.map { a ->
            val allNorm = BilingualSearchMap.normalizeForSearch(
                "${a.title} ${a.teacherName} ${a.section.orEmpty()} ${a.categoryName} ${a.sourceName}"
            )
            Triple(a, allNorm, BilingualSearchMap.compactForSearch(allNorm))
        }
    }

    val filteredAudios = remember(normalizedDetailAudios, state.query, state.categoryId) {
        val expanded = BilingualSearchMap.expandSearchQuery(state.query)
        normalizedDetailAudios.mapNotNull { (a, hay, hayCompact) ->
            val catOk = state.categoryId == "all" || a.categoryId == state.categoryId
            val qOk = expanded.normalized.isEmpty() ||
                BilingualSearchMap.matchesNormalized(expanded, hay, hayCompact)
            if (catOk && qOk) a else null
        }
    }

    val updatedLabel = remember(teacher.lastSyncedAt) {
        if (teacher.lastSyncedAt > 0L) {
            SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date(teacher.lastSyncedAt))
        } else ""
    }

    val detailListState = rememberLazyListState()
    val detailScope = rememberCoroutineScope()
    val showDetailScrollToTop by remember {
        derivedStateOf { detailListState.firstVisibleItemIndex >= 3 }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = detailListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.Top
    ) {
        item(key = "back_row") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DhammaEmbossedSecondaryButton(
                    onClick = onBack,
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    text = "ဆရာတော်စာရင်းသို့ ပြန်သွားရန်",
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("teacher_detail_back")
                )
                IconButton(onClick = onRefresh, enabled = !state.isLoading, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "ပြန်လည်ရယူရန်",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }

        // Profile Card
        item(key = "profile") {
            DhammaEmbossedCard(
                shapeRadius = 20.dp,
                modifier = Modifier
                    .dhammaSmoothScrollCard(detailListState, "profile")
                    .padding(bottom = 14.dp)
            ) {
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
                            size = 96.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(teacher.name, style = MaterialTheme.typography.titleLarge)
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (filteredAudios.isNotEmpty()) {
                            DhammaRaisedButton(
                                text = "အားလုံးဖွင့်မည်",
                                icon = Icons.Rounded.PlayArrow,
                                onClick = { onPlayAudio(filteredAudios.first(), filteredAudios) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DhammaEmbossedSecondaryButton(
                            onClick = onToggleFavoriteTeacher,
                            icon = if (isFavoriteTeacher) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            iconContentDescription = "အကြိုက်ဆုံး",
                            iconTint = if (isFavoriteTeacher) DangerCrimson else MaterialTheme.colorScheme.tertiary,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.width(52.dp)
                        )
                        DhammaEmbossedSecondaryButton(
                            onClick = onShareTeacher,
                            icon = Icons.Rounded.Share,
                            iconContentDescription = "မျှဝေရန်",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.width(52.dp)
                        )
                    }

                    if (filteredAudios.isNotEmpty()) {
                        val countLabel = minOf(filteredAudios.size, 20)
                        DhammaEmbossedSecondaryButton(
                            onClick = { onBatchDownload(filteredAudios.take(20)) },
                            icon = Icons.Rounded.Download,
                            text = "Offline Download ($countLabel ပုဒ် စီတန်းရန်)",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // In-Sayadaw search
        if (state.allAudios.isNotEmpty()) {
            item(key = "detail_search") {
                DhammaSearchBar(
                    value = state.query,
                    onValueChange = onQueryChange,
                    placeholder = "ဤဆရာတော်၏ တရားတော်များထဲတွင် ရှာဖွေပါ...",
                    testTag = "teacher_detail_search_input",
                    modifier = Modifier.padding(bottom = 14.dp)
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
                    val detailCatRowState = rememberLazyListState()
                    LazyRow(
                        state = detailCatRowState,
                        flingBehavior = rememberSnapFlingBehavior(lazyListState = detailCatRowState),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        items(chips, key = { it.first }) { (id, label) ->
                            DhammaEmbossedFilterPill(
                                label = label,
                                selected = state.categoryId == id,
                                onClick = { onCategoryChange(id) }
                            )
                        }
                    }
                }
            }
        }

        if (state.isLoading && state.allAudios.isEmpty()) {
            item(key = "loading") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "ဆရာတော်၏ တရားတော်များကို ပြင်ဆင်နေပါသည်...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (state.errorMessage != null && state.allAudios.isEmpty()) {
            item(key = "error") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier
                        .padding(bottom = 14.dp)
                        .testTag("teacher_detail_error_state")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        DhammaEmbossedSecondaryButton(
                            text = "ပြန်ကြိုးစားမည်",
                            icon = Icons.Rounded.Refresh,
                            onClick = onRefresh,
                            modifier = Modifier.testTag("teacher_detail_retry_button")
                        )
                    }
                }
            }
        } else if (filteredAudios.isEmpty()) {
            item(key = "empty") {
                DhammaEmbossedCard(
                    shapeRadius = 18.dp,
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (state.query.isNotBlank()) "ရှာဖွေမှုရလဒ်မရှိပါ" else "တရားတော် အသံဖိုင် မတွေ့ရှိပါ။",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            if (state.query.isNotBlank()) {
                item(key = "td_search_count") {
                    DhammaEmbossedCard(
                        shapeRadius = 14.dp,
                        modifier = Modifier.padding(bottom = 10.dp)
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
                                text = "ရှာဖွေမှုရလဒ် - ${formatNumber(filteredAudios.size)} ပုဒ်",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("teacher_detail_search_result_count")
                            )
                        }
                    }
                }
            }
            items(
                items = filteredAudios,
                key = { "td_audio_${it.id}" },
                contentType = { "audio_row" }
            ) { audio ->
                val itemKey = "td_audio_${audio.id}"
                val active = currentAudioId == audio.id
                DhammaEmbossedCard(
                    shapeRadius = 17.dp,
                    highlighted = active,
                    modifier = Modifier
                        .dhammaSmoothScrollCard(detailListState, itemKey)
                        .padding(bottom = 11.dp)
                ) {
                    AudioTrackRow(
                        audio = audio,
                        isActive = active,
                        isPlaying = isPlaying,
                        isFavorite = favoriteAudioIds.contains(audio.id),
                        downloadRecord = downloadsById[audio.id],
                        onPlay = { onPlayAudio(audio, filteredAudios) },
                        onToggleFavorite = { onToggleFavoriteAudio(audio) },
                        onDownload = { onDownload(audio) },
                        onCancelDownload = { onCancelDownload(audio.id) },
                        onAddToPlaylist = { playlistTargetAudio = audio }
                    )
                }
            }
        }
    }

    DhammaScrollToTopButton(
        visible = showDetailScrollToTop,
        onClick = {
            detailScope.launch {
                if (detailListState.firstVisibleItemIndex > 12) {
                    detailListState.scrollToItem(0)
                } else {
                    detailListState.animateScrollToItem(0)
                }
            }
        },
        testTag = "teacher_detail_scroll_to_top",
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
}
