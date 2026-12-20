package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaDisplayFormatter
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.SavedSection
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.ui.components.AddToPlaylistDialog
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedFilterPill
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaScrollToTopButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.dhammaSmoothScrollCard
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.theme.ClayMidnightLip
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayMidnightTop
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryLip
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryTop
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.SecondaryBaseLip
import com.dhammaaudiopro.ui.theme.SecondaryCapBottom
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldSoft

@Composable
fun SavedScreen(
    allSayadaws: List<Teacher>,
    savedAudioCache: Map<String, DhammaAudio>,
    favoriteAudioIds: Set<String>,
    favoriteTeacherIds: Set<String>,
    playlists: List<Playlist>,
    downloads: List<DownloadRecord>,
    downloadsById: Map<String, DownloadRecord> = emptyMap(),
    availableStorageBytes: Long,
    currentAudioId: String?,
    isPlaying: Boolean,
    selectedSection: SavedSection = SavedSection.FAVORITES,
    onSelectSection: (SavedSection) -> Unit = {},
    bottomPaddingDp: Int,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onSelectTeacher: (Teacher) -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onToggleFavoriteTeacher: (Teacher) -> Unit,
    onCreatePlaylist: (name: String, desc: String) -> Unit,
    onRenamePlaylist: (playlistId: String, name: String, desc: String) -> Unit = { _, _, _ -> },
    onDeletePlaylist: (String) -> Unit,
    onAddToPlaylist: (playlistId: String, audioId: String) -> Unit = { _, _ -> },
    onCreatePlaylistWithAudio: (name: String, audioId: String) -> Unit = { _, _ -> },
    onRemoveFromPlaylist: (playlistId: String, audioId: String) -> Unit,
    onDownload: (DhammaAudio) -> Unit = {},
    onCancelDownload: (String) -> Unit = {},
    onRetryDownload: (DownloadRecord) -> Unit,
    onPauseDownload: (String) -> Unit,
    onPauseAllDownloads: () -> Unit,
    onResumeAllDownloads: () -> Unit = {},
    onDeleteDownload: (String) -> Unit,
    onDeleteSelectedDownloads: (Set<String>) -> Unit = {},
    onDeleteAllDownloads: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    val subTab = selectedSection
    var searchQuery by remember { mutableStateOf("") }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var newPlaylistDesc by remember { mutableStateOf("") }
    var editingPlaylist by remember { mutableStateOf<Playlist?>(null) }
    var editPlaylistName by remember { mutableStateOf("") }
    var editPlaylistDesc by remember { mutableStateOf("") }
    var playlistDialogAudio by remember { mutableStateOf<DhammaAudio?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var confirmDeleteSelected by remember { mutableStateOf(false) }
    var confirmDeleteSingle by remember { mutableStateOf<DownloadRecord?>(null) }
    var downloadMediaFilter by remember { mutableStateOf<DhammaMediaType?>(null) }
    var isSelectMode by remember { mutableStateOf(false) }
    var selectedDownloadIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val expandedSearch = remember(searchQuery) { BilingualSearchMap.expandSearchQuery(searchQuery) }

    val favTeachers = remember(allSayadaws, favoriteTeacherIds, expandedSearch) {
        allSayadaws.filter { favoriteTeacherIds.contains(it.id) }
            .filter { t ->
                expandedSearch.normalized.isEmpty() ||
                    BilingualSearchMap.matchesText(expandedSearch, "${t.name} ${t.englishSlug} ${t.bio}")
            }
    }
    val favAudios = remember(savedAudioCache, favoriteAudioIds, expandedSearch) {
        favoriteAudioIds.mapNotNull { savedAudioCache[it] }
            .filter { a ->
                expandedSearch.normalized.isEmpty() ||
                    BilingualSearchMap.matchesText(
                        expandedSearch,
                        "${a.title} ${a.teacherName} ${a.section.orEmpty()} ${a.categoryName}"
                    )
            }
    }
    val filteredPlaylists = remember(playlists, expandedSearch, savedAudioCache) {
        if (expandedSearch.normalized.isEmpty()) playlists
        else playlists.filter { pl ->
            BilingualSearchMap.matchesText(expandedSearch, "${pl.name} ${pl.description}") ||
                pl.audioIds.any { id ->
                    val a = savedAudioCache[id]
                    a != null && BilingualSearchMap.matchesText(
                        expandedSearch,
                        "${a.title} ${a.teacherName} ${a.categoryName}"
                    )
                }
        }
    }
    val filteredDownloads = remember(downloads, expandedSearch, downloadMediaFilter) {
        downloads.filter { d ->
            val typeOk = downloadMediaFilter == null || d.mediaType == downloadMediaFilter
            val queryOk = expandedSearch.normalized.isEmpty() ||
                BilingualSearchMap.matchesText(expandedSearch, "${d.title} ${d.teacherName}")
            typeOk && queryOk
        }
    }
    val completedDownloads = remember(downloads) { downloads.filter { it.status == "completed" } }
    val activeDownloads = remember(downloads) { downloads.filter { it.status == "downloading" } }
    val pausedOrFailedDownloads = remember(downloads) { downloads.filter { it.status == "paused" || it.status == "failed" } }
    val totalDownloadedBytes = remember(completedDownloads) {
        completedDownloads.sumOf { if (it.bytesDownloaded > 0) it.bytesDownloaded else it.totalBytes }
    }
    val offlineQueue = remember(completedDownloads) { completedDownloads.map { it.toDhammaAudio() } }
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 3 }
    }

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
        item(key = "header") {
            PagodaAtmosphereBanner(
                photoRes = R.drawable.cover_vipassana_hall,
                photoDescription = "Serene Myanmar meditation hall",
                title = "သိမ်းဆည်းထားသည်",
                subtitle = "အကြိုက်ဆုံး တရားတော်များ၊ ကိုယ်ပိုင် Playlist နှင့် အော့ဖ်လိုင်း ဖိုင်များ",
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        // 3D Claymorphic Segmented Sub-tabs Toolbar
        item(key = "subtabs") {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val barShape = RoundedCornerShape(22.dp)
            val barCapShape = RoundedCornerShape(21.dp)
            val barLip = if (isDark) ClayMidnightLip else SecondaryBaseLip
            val barGrad = if (isDark) {
                listOf(ClayMidnightTop, ClayMidnightSurface)
            } else {
                listOf(Color.White, SecondaryCapBottom)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .shadow(elevation = 8.dp, shape = barShape, clip = false)
                    .clip(barShape)
                    .background(barLip)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 3.dp)
                        .clip(barCapShape)
                        .background(Brush.verticalGradient(barGrad))
                        .border(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.95f),
                            barCapShape
                        )
                        .padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    val tabItems = listOf(
                        Triple(SavedSection.FAVORITES, Icons.Rounded.Favorite, favoriteAudioIds.size + favoriteTeacherIds.size),
                        Triple(SavedSection.PLAYLISTS, Icons.AutoMirrored.Rounded.QueueMusic, playlists.size),
                        Triple(SavedSection.DOWNLOADS, Icons.Rounded.Download, completedDownloads.size)
                    )
                    tabItems.forEach { (tab, icon, count) ->
                        val active = subTab == tab
                        val lipColor = when {
                            !active -> Color.Transparent
                            isDark -> DarkNavyPrimaryLip
                            else -> Color(0xFF2B9BB0)
                        }
                        val capGrad = when {
                            active && isDark -> listOf(DarkNavyPrimaryTop, DarkNavyPrimaryBottom)
                            active -> listOf(Color(0xFFBDF7FD), Color(0xFF6FE4EE), Color(0xFF45C6D8))
                            else -> listOf(Color.Transparent, Color.Transparent)
                        }
                        val iconTint = when {
                            active && isDark -> WarmGoldSoft
                            active -> InkCharcoal
                            isDark -> WarmGoldAccent.copy(alpha = 0.85f)
                            else -> InkCharcoal
                        }
                        val labelColor = when {
                            active && isDark -> WarmGoldSoft
                            active -> InkCharcoal
                            isDark -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> InkCharcoal
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .shadow(elevation = if (active) 5.dp else 0.dp, shape = RoundedCornerShape(16.dp), clip = false)
                                .clip(RoundedCornerShape(16.dp))
                                .background(lipColor)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = if (active) 3.dp else 0.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(Brush.verticalGradient(capGrad))
                                    .then(
                                        if (active) {
                                            Modifier.border(
                                                1.dp,
                                                if (isDark) WarmGoldAccent.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.35f),
                                                RoundedCornerShape(15.dp)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable { onSelectSection(tab) }
                                    .padding(horizontal = 6.dp)
                                    .testTag("saved_tab_${tab.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${tab.label} ($count)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3D Tactile Search Bar
        item(key = "search") {
            DhammaSearchBar(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "သိမ်းဆည်းထားသည်များထဲတွင် ရှာဖွေပါ...",
                testTag = "saved_search_input",
                modifier = Modifier.padding(bottom = 14.dp)
            )
        }

        when (subTab) {
            SavedSection.FAVORITES -> {
                if (favTeachers.isEmpty() && favAudios.isEmpty()) {
                    item(key = "fav_empty") {
                        EmptySavedCard(
                            if (searchQuery.isNotBlank()) "ရှာဖွေမှုရလဒ်မရှိပါ"
                            else "အကြိုက်ဆုံး တရားတော် သို့မဟုတ် ဆရာတော် မရှိသေးပါ။"
                        )
                    }
                } else {
                    if (favTeachers.isNotEmpty()) {
                        item(key = "fav_teachers_title") {
                            Text(
                                text = "အကြိုက်ဆုံး ဆရာတော်များ (${favTeachers.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        items(
                            items = favTeachers,
                            key = { "fav_t_${it.id}" },
                            contentType = { "fav_teacher_row" }
                        ) { teacher ->
                            val itemKey = "fav_t_${teacher.id}"
                            DhammaEmbossedCard(
                                shapeRadius = 16.dp,
                                onClick = { onSelectTeacher(teacher) },
                                modifier = Modifier
                                    .dhammaSmoothScrollCard(listState, itemKey)
                                    .padding(bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TeacherAvatar(name = teacher.name, photoUrl = teacher.photoUrl, size = 48.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(teacher.name, style = MaterialTheme.typography.titleSmall)
                                        Text("${teacher.audioCount} ပုဒ်", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onToggleFavoriteTeacher(teacher) }) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = "ဖယ်ရှားရန်", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }

                    if (favAudios.isNotEmpty()) {
                        item(key = "fav_audios_title") {
                            if (searchQuery.isNotBlank()) {
                                DhammaEmbossedCard(
                                    shapeRadius = 14.dp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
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
                                            text = "ရှာဖွေမှုရလဒ် - ${formatNumber(favAudios.size)} ပုဒ်",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "အကြိုက်ဆုံး တရားတော်များ (${favAudios.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )
                            }
                        }
                        items(
                            items = favAudios,
                            key = { "fav_a_${it.id}" },
                            contentType = { "fav_audio_row" }
                        ) { audio ->
                            val itemKey = "fav_a_${audio.id}"
                            val active = currentAudioId == audio.id
                            DhammaEmbossedCard(
                                shapeRadius = 17.dp,
                                highlighted = active,
                                modifier = Modifier
                                    .dhammaSmoothScrollCard(listState, itemKey)
                                    .padding(bottom = 11.dp)
                            ) {
                                AudioTrackRow(
                                    audio = audio,
                                    isActive = active,
                                    isPlaying = isPlaying,
                                    isFavorite = true,
                                    downloadRecord = downloadsById[audio.id],
                                    onPlay = { onPlayAudio(audio, favAudios) },
                                    onToggleFavorite = { onToggleFavoriteAudio(audio) },
                                    onDownload = { onDownload(audio) },
                                    onCancelDownload = { onCancelDownload(audio.id) },
                                    onAddToPlaylist = { playlistDialogAudio = audio }
                                )
                            }
                        }
                    }
                }
            }

            SavedSection.PLAYLISTS -> {
                item(key = "pl_create_btn") {
                    DhammaRaisedButton(
                        text = "Playlist အသစ် ဖန်တီးရန်",
                        icon = Icons.Rounded.Add,
                        onClick = { showCreatePlaylist = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                            .testTag("saved_create_playlist_button")
                    )
                }

                if (filteredPlaylists.isEmpty()) {
                    item(key = "pl_empty") {
                        EmptySavedCard(
                            if (searchQuery.isNotBlank()) "ရှာဖွေမှုရလဒ်မရှိပါ"
                            else "ကိုယ်ပိုင် စာရင်း မရှိသေးပါ။"
                        )
                    }
                } else {
                    items(
                        items = filteredPlaylists,
                        key = { "pl_${it.id}" },
                        contentType = { "playlist_card" }
                    ) { pl ->
                        val itemKey = "pl_${pl.id}"
                        val tracks = remember(pl.audioIds, savedAudioCache) {
                            pl.audioIds.mapNotNull { savedAudioCache[it] }
                        }
                        DhammaEmbossedCard(
                            shapeRadius = 18.dp,
                            modifier = Modifier
                                .dhammaSmoothScrollCard(listState, itemKey)
                                .padding(bottom = 12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                        if (pl.description.isNotBlank()) {
                                            Text(pl.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${tracks.size} ပုဒ်", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Row {
                                        if (tracks.isNotEmpty()) {
                                            IconButton(onClick = { onPlayAudio(tracks.first(), tracks) }) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = "ဖွင့်ရန်", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                editingPlaylist = pl
                                                editPlaylistName = pl.name
                                                editPlaylistDesc = pl.description
                                            },
                                            modifier = Modifier.testTag("rename_playlist_${pl.id}")
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Playlist အမည်ပြင်ရန်", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Playlist ဖျက်ရန်", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                                if (tracks.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    tracks.forEachIndexed { idx, audio ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onPlayAudio(audio, tracks) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = DhammaDisplayFormatter.formatAudioTitle(audio.title, audio.section, audio.categoryName),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = if (currentAudioId == audio.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = audio.teacherName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onRemoveFromPlaylist(pl.id, audio.id) }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "ဖယ်ရှားရန်", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (idx < tracks.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SavedSection.DOWNLOADS -> {
                item(key = "storage_card") {
                    DhammaEmbossedCard(
                        shapeRadius = 18.dp,
                        modifier = Modifier.padding(bottom = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.Storage,
                                    tone = BadgeTone.TEAL,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "စက်ထဲရှိ ဖိုင်များ · ${completedDownloads.size} ဖိုင် (${formatBytes(totalDownloadedBytes)})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    if (availableStorageBytes > 0L) {
                                        Text(
                                            text = "ကျန်ရှိနေသော နေရာလွတ်: ${formatBytes(availableStorageBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (activeDownloads.isNotEmpty() || pausedOrFailedDownloads.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (activeDownloads.isNotEmpty()) {
                                        DhammaEmbossedSecondaryButton(
                                            onClick = onPauseAllDownloads,
                                            icon = Icons.Rounded.Pause,
                                            text = "အားလုံးရပ်",
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (pausedOrFailedDownloads.isNotEmpty()) {
                                        DhammaEmbossedSecondaryButton(
                                            onClick = onResumeAllDownloads,
                                            icon = Icons.Rounded.PlayArrow,
                                            text = "အားလုံးဆက်လုပ်",
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("saved_resume_all_downloads_button")
                                        )
                                    }
                                }
                            }
                            if (downloads.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DhammaEmbossedSecondaryButton(
                                        onClick = {
                                            isSelectMode = !isSelectMode
                                            if (!isSelectMode) selectedDownloadIds = emptySet()
                                        },
                                        icon = Icons.Rounded.CheckBox,
                                        text = if (isSelectMode) "ပိတ်ရန်" else "ရွေးချယ်ရန်",
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("downloads_select_mode_button")
                                    )
                                    DhammaEmbossedSecondaryButton(
                                        onClick = { confirmDeleteAll = true },
                                        icon = Icons.Rounded.Delete,
                                        iconTint = MaterialTheme.colorScheme.error,
                                        text = "အားလုံးဖျက်",
                                        textColor = MaterialTheme.colorScheme.onSurface,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (downloads.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DhammaEmbossedFilterPill(
                                        label = "အားလုံး",
                                        selected = downloadMediaFilter == null,
                                        onClick = { downloadMediaFilter = null },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier
                                            .weight(1.0f)
                                            .testTag("downloads_filter_all")
                                    )
                                    DhammaEmbossedFilterPill(
                                        label = "အသံ",
                                        selected = downloadMediaFilter == DhammaMediaType.AUDIO,
                                        onClick = { downloadMediaFilter = DhammaMediaType.AUDIO },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .testTag("downloads_filter_audio")
                                    )
                                    DhammaEmbossedFilterPill(
                                        label = "ဗီဒီယို",
                                        selected = downloadMediaFilter == DhammaMediaType.VIDEO,
                                        onClick = { downloadMediaFilter = DhammaMediaType.VIDEO },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier
                                            .weight(0.95f)
                                            .testTag("downloads_filter_video")
                                    )
                                    DhammaEmbossedFilterPill(
                                        label = "တရားစာပေ",
                                        selected = downloadMediaFilter == DhammaMediaType.PDF,
                                        onClick = { downloadMediaFilter = DhammaMediaType.PDF },
                                        horizontalPadding = 6.dp,
                                        modifier = Modifier
                                            .weight(1.35f)
                                            .testTag("downloads_filter_pdf")
                                    )
                                }
                            }
                            if (isSelectMode && filteredDownloads.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val allVisibleSelected = filteredDownloads.all { selectedDownloadIds.contains(it.audioId) }
                                    DhammaEmbossedSecondaryButton(
                                        text = if (allVisibleSelected) "အားလုံးဖြုတ်" else "အားလုံးရွေး",
                                        onClick = {
                                            selectedDownloadIds = if (allVisibleSelected) {
                                                emptySet()
                                            } else {
                                                filteredDownloads.map { it.audioId }.toSet()
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("downloads_select_all_toggle")
                                    )
                                    DhammaRaisedButton(
                                        text = "ရွေးထားသည်ဖျက် (${selectedDownloadIds.size})",
                                        icon = Icons.Rounded.Delete,
                                        isDestructive = true,
                                        enabled = selectedDownloadIds.isNotEmpty(),
                                        onClick = { confirmDeleteSelected = true },
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .testTag("downloads_delete_selected_button")
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredDownloads.isEmpty()) {
                    item(key = "dl_empty") {
                        EmptySavedCard(
                            if (searchQuery.isNotBlank()) "ရှာဖွေမှုရလဒ်မရှိပါ"
                            else "ဒေါင်းလုဒ်လုပ်ထားသော ဖိုင် မရှိသေးပါ။"
                        )
                    }
                } else {
                    if (searchQuery.isNotBlank()) {
                        item(key = "dl_search_count") {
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
                                        text = "ရှာဖွေမှုရလဒ် - ${formatNumber(filteredDownloads.size)} ပုဒ်",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    items(
                        items = filteredDownloads,
                        key = { "dl_${it.audioId}" },
                        contentType = { "download_row" }
                    ) { rec ->
                        val itemKey = "dl_${rec.audioId}"
                        val isDone = rec.status == "completed"
                        val isDownloading = rec.status == "downloading"
                        val isFailed = rec.status == "failed"
                        val active = currentAudioId == rec.audioId

                        val isSelected = selectedDownloadIds.contains(rec.audioId)
                        DhammaEmbossedCard(
                            shapeRadius = 16.dp,
                            highlighted = isSelected || active,
                            onClick = when {
                                isSelectMode -> {
                                    {
                                        selectedDownloadIds = if (isSelected) {
                                            selectedDownloadIds - rec.audioId
                                        } else {
                                            selectedDownloadIds + rec.audioId
                                        }
                                    }
                                }
                                isDone -> {
                                    { onPlayAudio(rec.toDhammaAudio(), offlineQueue) }
                                }
                                else -> null
                            },
                            modifier = Modifier
                                .dhammaSmoothScrollCard(listState, itemKey)
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isSelectMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            selectedDownloadIds = if (checked) {
                                                selectedDownloadIds + rec.audioId
                                            } else {
                                                selectedDownloadIds - rec.audioId
                                            }
                                        },
                                        modifier = Modifier.testTag("dl_checkbox_${rec.audioId}")
                                    )
                                }
                                DhammaCoverImage(
                                    categoryId = "cat-discourse",
                                    customUrl = rec.coverUrl,
                                    contentDescription = rec.title,
                                    modifier = Modifier.size(46.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = DhammaDisplayFormatter.formatAudioTitle(rec.title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = rec.teacherName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    when {
                                         isDone -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                             Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldDone, modifier = Modifier.size(14.dp))
                                             val typeLabel = when (rec.mediaType) {
                                                 DhammaMediaType.VIDEO -> "ဗီဒီယို · "
                                                 DhammaMediaType.PDF -> if (rec.pageCount > 0) "တရားစာပေ (${rec.pageCount} မျက်နှာ) · " else "တရားစာပေ · "
                                                 DhammaMediaType.AUDIO -> ""
                                             }
                                             Text("${typeLabel}ဖွင့်ရန် အသင့် · ${formatBytes(rec.bytesDownloaded)}", style = MaterialTheme.typography.labelSmall, color = EmeraldDone)
                                         }
                                         isDownloading -> Column {
                                             LinearProgressIndicator(
                                                 progress = { (rec.progress / 100f).coerceIn(0f, 1f) },
                                                 modifier = Modifier
                                                     .fillMaxWidth()
                                                     .height(4.dp)
                                                     .clip(RoundedCornerShape(99.dp)),
                                                 color = MaterialTheme.colorScheme.primary
                                             )
                                             Text("ဒေါင်းလုဒ်လုပ်နေသည် · ${rec.progress}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                         }
                                         isFailed -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                             Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(14.dp))
                                             Text(rec.errorMessage ?: "မအောင်မြင်ပါ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                         }
                                         else -> Text("ခေတ္တရပ်ထားသည် · ${rec.progress}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                     }
                                 }
                                 Row(
                                     verticalAlignment = Alignment.CenterVertically,
                                     horizontalArrangement = Arrangement.spacedBy(2.dp)
                                 ) {
                                     if (isDone) {
                                         IconButton(onClick = { onPlayAudio(rec.toDhammaAudio(), offlineQueue) }) {
                                             Box(
                                                 modifier = Modifier
                                                     .size(36.dp)
                                                     .clip(RoundedCornerShape(11.dp))
                                                     .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                     .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                                                 contentAlignment = Alignment.Center
                                             ) {
                                                 Icon(
                                                     imageVector = if (active && isPlaying && rec.mediaType == DhammaMediaType.AUDIO) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                     contentDescription = if (rec.mediaType == DhammaMediaType.PDF) "စာအုပ် ဖတ်ရန်" else "ဖွင့်ရန်",
                                                     tint = MaterialTheme.colorScheme.primary,
                                                     modifier = Modifier.size(20.dp)
                                                 )
                                             }
                                         }
                                     } else if (isDownloading) {
                                         IconButton(onClick = { onPauseDownload(rec.audioId) }) {
                                             Box(
                                                 modifier = Modifier
                                                     .size(36.dp)
                                                     .clip(RoundedCornerShape(11.dp))
                                                     .background(MaterialTheme.colorScheme.surfaceVariant)
                                                     .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                                                 contentAlignment = Alignment.Center
                                             ) {
                                                 Icon(Icons.Rounded.Pause, contentDescription = "ခေတ္တရပ်ရန်", modifier = Modifier.size(19.dp))
                                             }
                                         }
                                     } else {
                                         IconButton(onClick = { onRetryDownload(rec) }) {
                                             Box(
                                                 modifier = Modifier
                                                     .size(36.dp)
                                                     .clip(RoundedCornerShape(11.dp))
                                                     .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                                     .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f), RoundedCornerShape(11.dp)),
                                                 contentAlignment = Alignment.Center
                                             ) {
                                                 Icon(Icons.Rounded.Refresh, contentDescription = "ပြန်လည်ဒေါင်းလုဒ်လုပ်ရန်", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                             }
                                         }
                                     }
                                     IconButton(onClick = { confirmDeleteSingle = rec }) {
                                         Box(
                                             modifier = Modifier
                                                 .size(36.dp)
                                                 .clip(RoundedCornerShape(11.dp))
                                                 .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                                                 .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.24f), RoundedCornerShape(11.dp)),
                                             contentAlignment = Alignment.Center
                                         ) {
                                             Icon(Icons.Rounded.Delete, contentDescription = "ဖျက်ရန်", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                         }
                                     }
                                 }
                             }
                         }
                    }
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
        testTag = "saved_scroll_to_top",
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = (bottomPaddingDp + 16).dp)
    )
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Playlist အသစ် ဖန်တီးရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Playlist အမည်") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPlaylistDesc,
                        onValueChange = { newPlaylistDesc = it },
                        label = { Text("အကြောင်းအရာ (ရွေးချယ်ရန်)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "ဖန်တီးမည်",
                    icon = Icons.Rounded.Add,
                    onClick = {
                        onCreatePlaylist(newPlaylistName, newPlaylistDesc)
                        newPlaylistName = ""
                        newPlaylistDesc = ""
                        showCreatePlaylist = false
                    },
                    enabled = newPlaylistName.trim().isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) {
                    Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    editingPlaylist?.let { pl ->
        AlertDialog(
            onDismissRequest = { editingPlaylist = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Playlist အမည်ပြင်ရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editPlaylistName,
                        onValueChange = { editPlaylistName = it },
                        label = { Text("Playlist အမည်") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("rename_playlist_name_input")
                    )
                    OutlinedTextField(
                        value = editPlaylistDesc,
                        onValueChange = { editPlaylistDesc = it },
                        label = { Text("အကြောင်းအရာ (ရွေးချယ်ရန်)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "သိမ်းဆည်းမည်",
                    icon = Icons.Rounded.Edit,
                    onClick = {
                        onRenamePlaylist(pl.id, editPlaylistName, editPlaylistDesc)
                        editingPlaylist = null
                    },
                    enabled = editPlaylistName.trim().isNotEmpty(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { editingPlaylist = null }) {
                    Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    playlistDialogAudio?.let { target ->
        AddToPlaylistDialog(
            audio = target,
            playlists = playlists,
            onDismiss = { playlistDialogAudio = null },
            onAddToExisting = { plId ->
                onAddToPlaylist(plId, target.id)
                playlistDialogAudio = null
            },
            onCreateAndAdd = { name ->
                onCreatePlaylistWithAudio(name, target.id)
                playlistDialogAudio = null
            }
        )
    }

    confirmDeleteSingle?.let { rec ->
        val sizeText = if (rec.bytesDownloaded > 0L) " (${formatBytes(rec.bytesDownloaded)})" else ""
        AlertDialog(
            onDismissRequest = { confirmDeleteSingle = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("အော့ဖ်လိုင်း ဖိုင် ဖျက်မလား?") },
            text = {
                Text(
                    text = "“${DhammaDisplayFormatter.formatAudioTitle(rec.title)}” ဖိုင်$sizeText ကို စက်အတွင်းမှ ဖျက်ပါမည်။ အင်တာနက်ရှိချိန်တွင် ပြန်လည် သိမ်းဆည်းနိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DhammaEmbossedSecondaryButton(
                        text = "မလုပ်တော့ပါ",
                        onClick = { confirmDeleteSingle = null },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                    DhammaRaisedButton(
                        text = "ဖျက်မည်",
                        icon = Icons.Rounded.Delete,
                        isDestructive = true,
                        onClick = {
                            onDeleteDownload(rec.audioId)
                            confirmDeleteSingle = null
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            },
            dismissButton = null
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("အော့ဖ်လိုင်း ဖိုင်အားလုံး ဖျက်မလား?") },
            text = {
                val summaryText = if (completedDownloads.isNotEmpty()) {
                    "အော့ဖ်လိုင်း တရားတော် ${completedDownloads.size} ဖိုင် (${formatBytes(totalDownloadedBytes)}) အားလုံးကို စက်အတွင်းမှ ဖျက်ပါမည်။"
                } else {
                    "အော့ဖ်လိုင်း စာရင်းထဲရှိ ဖိုင် ${downloads.size} ခု အားလုံးကို စက်အတွင်းမှ ဖျက်ပါမည်။"
                }
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DhammaEmbossedSecondaryButton(
                        text = "မလုပ်တော့ပါ",
                        onClick = { confirmDeleteAll = false },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                    DhammaRaisedButton(
                        text = "အားလုံးဖျက်မည်",
                        icon = Icons.Rounded.Delete,
                        isDestructive = true,
                        onClick = {
                            onDeleteAllDownloads()
                            isSelectMode = false
                            selectedDownloadIds = emptySet()
                            confirmDeleteAll = false
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                }
            },
            dismissButton = null
        )
    }

    if (confirmDeleteSelected && selectedDownloadIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSelected = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("ရွေးချယ်ထားသော အော့ဖ်လိုင်း ဖိုင်များ ဖျက်မလား?") },
            text = {
                Text(
                    text = "အော့ဖ်လိုင်း ဖိုင် ${selectedDownloadIds.size} ခုကိုသာ စက်အတွင်းမှ ဖျက်ပါမည်။ အကြိုက်ဆုံး၊ Playlist နှင့် နားထောင်မှုမှတ်တမ်းများ မပျက်ပါ။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            confirmButton = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DhammaEmbossedSecondaryButton(
                        text = "မလုပ်တော့ပါ",
                        onClick = { confirmDeleteSelected = false },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    )
                    DhammaRaisedButton(
                        text = "ဖျက်မည် (${selectedDownloadIds.size})",
                        icon = Icons.Rounded.Delete,
                        isDestructive = true,
                        onClick = {
                            onDeleteSelectedDownloads(selectedDownloadIds)
                            selectedDownloadIds = emptySet()
                            isSelectMode = false
                            confirmDeleteSelected = false
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_delete_selected_downloads_button")
                    )
                }
            },
            dismissButton = null
        )
    }
}

@Composable
private fun EmptySavedCard(message: String) {
    DhammaEmbossedCard(shapeRadius = 18.dp) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun DownloadRecord.toDhammaAudio() = DhammaAudio(
    id = audioId,
    title = title,
    teacherId = sayadawId,
    teacherName = teacherName,
    categoryId = "cat-discourse",
    categoryName = "အော့ဖ်လိုင်း",
    audioUrl = audioUrl,
    coverUrl = coverUrl,
    durationSec = durationSec,
    format = format,
    publishedAt = downloadedAt,
    mediaType = mediaType,
    fileSizeBytes = totalBytes.takeIf { it > 0L } ?: bytesDownloaded,
    pageCount = pageCount,
    localFilePath = localFilePath,
    fileHash = fileHash
)
