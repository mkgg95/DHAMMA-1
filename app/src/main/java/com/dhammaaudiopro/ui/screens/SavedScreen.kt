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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DownloadRecord
import com.dhammaaudiopro.data.model.Playlist
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.ui.components.AudioTrackRow
import com.dhammaaudiopro.ui.components.DhammaCoverImage
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.TeacherAvatar
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent

private enum class SavedSubTab(val label: String) {
    FAVORITES("အကြိုက်ဆုံး"),
    PLAYLISTS("Playlist"),
    DOWNLOADS("Offline")
}

@Composable
fun SavedScreen(
    allSayadaws: List<Teacher>,
    savedAudioCache: Map<String, DhammaAudio>,
    favoriteAudioIds: Set<String>,
    favoriteTeacherIds: Set<String>,
    playlists: List<Playlist>,
    downloads: List<DownloadRecord>,
    availableStorageBytes: Long,
    currentAudioId: String?,
    isPlaying: Boolean,
    bottomPaddingDp: Int,
    onPlayAudio: (DhammaAudio, List<DhammaAudio>) -> Unit,
    onSelectTeacher: (Teacher) -> Unit,
    onToggleFavoriteAudio: (DhammaAudio) -> Unit,
    onToggleFavoriteTeacher: (Teacher) -> Unit,
    onCreatePlaylist: (name: String, desc: String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onRemoveFromPlaylist: (playlistId: String, audioId: String) -> Unit,
    onRetryDownload: (DownloadRecord) -> Unit,
    onPauseDownload: (String) -> Unit,
    onPauseAllDownloads: () -> Unit,
    onDeleteDownload: (String) -> Unit,
    onDeleteAllDownloads: () -> Unit
) {
    var subTab by remember { mutableStateOf(SavedSubTab.FAVORITES) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var newPlaylistDesc by remember { mutableStateOf("") }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var confirmDeleteSingle by remember { mutableStateOf<DownloadRecord?>(null) }

    val q = searchQuery.trim().lowercase()

    val favTeachers = remember(allSayadaws, favoriteTeacherIds, q) {
        allSayadaws.filter { favoriteTeacherIds.contains(it.id) }
            .filter { q.isEmpty() || it.name.lowercase().contains(q) }
    }
    val favAudios = remember(savedAudioCache, favoriteAudioIds, q) {
        favoriteAudioIds.mapNotNull { savedAudioCache[it] }
            .filter {
                q.isEmpty() || it.title.lowercase().contains(q) || it.teacherName.lowercase().contains(q)
            }
    }
    val filteredPlaylists = remember(playlists, q, savedAudioCache) {
        if (q.isEmpty()) playlists
        else playlists.filter { pl ->
            pl.name.lowercase().contains(q) ||
                pl.description.lowercase().contains(q) ||
                pl.audioIds.any { id ->
                    val a = savedAudioCache[id]
                    a != null && (a.title.lowercase().contains(q) || a.teacherName.lowercase().contains(q))
                }
        }
    }
    val filteredDownloads = remember(downloads, q) {
        if (q.isEmpty()) downloads
        else downloads.filter { it.title.lowercase().contains(q) || it.teacherName.lowercase().contains(q) }
    }
    val completedDownloads = remember(downloads) { downloads.filter { it.status == "completed" } }
    val activeDownloads = remember(downloads) { downloads.filter { it.status == "downloading" } }
    val totalDownloadedBytes = remember(completedDownloads) {
        completedDownloads.sumOf { if (it.bytesDownloaded > 0) it.bytesDownloaded else it.totalBytes }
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
                photoRes = R.drawable.cover_vipassana_hall,
                photoDescription = "Serene Myanmar meditation hall",
                title = "သိမ်းဆည်းထားသည်",
                subtitle = "အကြိုက်ဆုံး တရားတော်များ၊ ကိုယ်ပိုင် Playlist နှင့် Offline ဖိုင်များ"
            )
        }

        // 3D Tactile Segmented Sub-tabs
        item(key = "subtabs") {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(17.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(17.dp))
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val tabItems = listOf(
                    Triple(SavedSubTab.FAVORITES, Icons.Rounded.Favorite, favoriteAudioIds.size + favoriteTeacherIds.size),
                    Triple(SavedSubTab.PLAYLISTS, Icons.AutoMirrored.Rounded.QueueMusic, playlists.size),
                    Triple(SavedSubTab.DOWNLOADS, Icons.Rounded.Download, completedDownloads.size)
                )
                tabItems.forEach { (tab, icon, count) ->
                    val active = subTab == tab
                    val lipColor = if (active) PrimaryBaseShadow else Color.Transparent
                    val capGrad = if (active) {
                        listOf(PrimaryCapHighlight, DeepTealPrimary)
                    } else {
                        listOf(Color.Transparent, Color.Transparent)
                    }
                    // Strictly distinct Icon tint vs Label ink (never same color)
                    val iconTint = when {
                        active -> SageMintAccent
                        isDark -> SageMintAccent.copy(alpha = 0.72f)
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val labelColor = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .shadow(elevation = if (active) 4.dp else 0.dp, shape = RoundedCornerShape(13.dp), clip = false)
                            .clip(RoundedCornerShape(13.dp))
                            .background(lipColor)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = if (active) 2.5.dp else 0.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(capGrad))
                                .then(
                                    if (active) {
                                        Modifier.border(
                                            1.dp,
                                            Color.White.copy(alpha = 0.28f),
                                            RoundedCornerShape(12.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { subTab = tab }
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

        // Search input
        item(key = "search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("သိမ်းဆည်းထားသည်များထဲတွင် ရှာဖွေပါ...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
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

        when (subTab) {
            SavedSubTab.FAVORITES -> {
                if (favTeachers.isEmpty() && favAudios.isEmpty()) {
                    item(key = "fav_empty") {
                        EmptySavedCard("အကြိုက်ဆုံး တရားတော် (သို့) ဆရာတော် မသိမ်းဆည်းရသေးပါ။\nနှလုံးသားပုံ ခလုတ်ကို နှိပ်၍ သိမ်းဆည်းနိုင်ပါသည်။")
                    }
                } else {
                    if (favTeachers.isNotEmpty()) {
                        item(key = "fav_teachers_title") {
                            Text("အကြိုက်ဆုံး ဆရာတော်များ (${favTeachers.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        item(key = "fav_teachers_card") {
                            GlassCard {
                                Column {
                                    favTeachers.forEachIndexed { idx, teacher ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onSelectTeacher(teacher) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            TeacherAvatar(name = teacher.name, photoUrl = teacher.photoUrl, size = 44.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(teacher.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${teacher.audioCount} ပုဒ်", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            IconButton(onClick = { onToggleFavoriteTeacher(teacher) }) {
                                                Icon(Icons.Rounded.Favorite, contentDescription = "ဖယ်ရှားရန်", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        if (idx < favTeachers.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (favAudios.isNotEmpty()) {
                        item(key = "fav_audios_title") {
                            Text("အကြိုက်ဆုံး တရားတော်များ (${favAudios.size})", style = MaterialTheme.typography.titleMedium)
                        }
                        item(key = "fav_audios_card") {
                            GlassCard {
                                Column {
                                    favAudios.forEachIndexed { idx, audio ->
                                        AudioTrackRow(
                                            audio = audio,
                                            isActive = currentAudioId == audio.id,
                                            isPlaying = isPlaying,
                                            isFavorite = true,
                                            onPlay = { onPlayAudio(audio, favAudios) },
                                            onToggleFavorite = { onToggleFavoriteAudio(audio) }
                                        )
                                        if (idx < favAudios.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            SavedSubTab.PLAYLISTS -> {
                item(key = "pl_create_btn") {
                    DhammaRaisedButton(
                        text = "Playlist အသစ် ဖန်တီးရန်",
                        icon = Icons.Rounded.Add,
                        onClick = { showCreatePlaylist = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("saved_create_playlist_button")
                    )
                }

                if (filteredPlaylists.isEmpty()) {
                    item(key = "pl_empty") {
                        EmptySavedCard("ကိုယ်ပိုင် Playlist မရှိသေးပါ။\nအပေါ်ရှိ ခလုတ်ဖြင့် ဖန်တီးနိုင်ပါသည်။")
                    }
                } else {
                    filteredPlaylists.forEach { pl ->
                        item(key = pl.id) {
                            val tracks = pl.audioIds.mapNotNull { savedAudioCache[it] }
                            GlassCard {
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
                                                        text = audio.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = if (currentAudioId == audio.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(audio.teacherName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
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
            }

            SavedSubTab.DOWNLOADS -> {
                item(key = "storage_card") {
                    GlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Offline သိမ်းဆည်းမှု · ${completedDownloads.size} ဖိုင် (${formatBytes(totalDownloadedBytes)})",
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
                            if (activeDownloads.isNotEmpty() || downloads.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (activeDownloads.isNotEmpty()) {
                                        DhammaEmbossedSecondaryButton(
                                            onClick = onPauseAllDownloads,
                                            icon = Icons.Rounded.Pause,
                                            text = "အားလုံးရပ်",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (downloads.isNotEmpty()) {
                                        DhammaEmbossedSecondaryButton(
                                            onClick = { confirmDeleteAll = true },
                                            icon = Icons.Rounded.Delete,
                                            iconTint = MaterialTheme.colorScheme.error,
                                            text = "အားလုံးဖျက်",
                                            textColor = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredDownloads.isEmpty()) {
                    item(key = "dl_empty") {
                        EmptySavedCard("Offline Download လုပ်ထားသော တရားတော် မရှိသေးပါ။\nအင်တာနက်မလိုဘဲ နာယူရန် တရားတော်ဘေးရှိ Download ခလုတ်ကို နှိပ်ပါ။")
                    }
                } else {
                    val offlineQueue = completedDownloads.map { it.toDhammaAudio() }
                    item(key = "dl_list") {
                        GlassCard {
                            Column {
                                filteredDownloads.forEachIndexed { idx, rec ->
                                    val isDone = rec.status == "completed"
                                    val isDownloading = rec.status == "downloading"
                                    val isFailed = rec.status == "failed"
                                    val active = currentAudioId == rec.audioId

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = isDone) {
                                                onPlayAudio(rec.toDhammaAudio(), offlineQueue)
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        DhammaCoverImage(
                                            categoryId = "cat-discourse",
                                            customUrl = rec.coverUrl,
                                            contentDescription = rec.title,
                                            modifier = Modifier.size(46.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = rec.teacherName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            when {
                                                isDone -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldDone, modifier = Modifier.size(14.dp))
                                                    Text("Offline အသင့် · ${formatBytes(rec.bytesDownloaded)}", style = MaterialTheme.typography.labelSmall, color = EmeraldDone)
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
                                        if (isDone) {
                                            IconButton(onClick = { onPlayAudio(rec.toDhammaAudio(), offlineQueue) }) {
                                                Icon(
                                                    imageVector = if (active && isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = "ဖွင့်ရန်",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        } else if (isDownloading) {
                                            IconButton(onClick = { onPauseDownload(rec.audioId) }) {
                                                Icon(Icons.Rounded.Pause, contentDescription = "ခေတ္တရပ်ရန်")
                                            }
                                        } else {
                                            IconButton(onClick = { onRetryDownload(rec) }) {
                                                Icon(Icons.Rounded.Refresh, contentDescription = "ပြန်လည်ဒေါင်းလုဒ်လုပ်ရန်", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        IconButton(onClick = { confirmDeleteSingle = rec }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "ဖျက်ရန်", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    if (idx < filteredDownloads.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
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

    confirmDeleteSingle?.let { rec ->
        AlertDialog(
            onDismissRequest = { confirmDeleteSingle = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Offline ဖိုင် ဖျက်မလား?") },
            text = { Text("“${rec.title}” ကို စက်အတွင်းမှ အပြီးတိုင် ဖျက်ပါမည်။") },
            confirmButton = {
                DhammaRaisedButton(
                    text = "ဖျက်မည်",
                    icon = Icons.Rounded.Delete,
                    isDestructive = true,
                    onClick = {
                        onDeleteDownload(rec.audioId)
                        confirmDeleteSingle = null
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSingle = null }) {
                    Text("မလုပ်တော့ပါ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Offline ဖိုင်အားလုံး ဖျက်မလား?") },
            text = { Text("သိမ်းဆည်းထားသော Offline တရားတော်အားလုံးကို စက်အတွင်းမှ ဖျက်ပါမည်။") },
            confirmButton = {
                DhammaRaisedButton(
                    text = "အားလုံးဖျက်မည်",
                    icon = Icons.Rounded.Delete,
                    isDestructive = true,
                    onClick = {
                        onDeleteAllDownloads()
                        confirmDeleteAll = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text("မလုပ်တော့ပါ", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun EmptySavedCard(message: String) {
    GlassCard {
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
    categoryName = "Offline",
    audioUrl = audioUrl,
    coverUrl = coverUrl,
    durationSec = durationSec,
    format = format,
    publishedAt = downloadedAt
)
