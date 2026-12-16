package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.DhammaAudio
import com.dhammaaudiopro.data.model.DhammaCategory
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DiscoveryDateFilter
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.model.Teacher
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.theme.ClayOrangeAccent
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.viewmodel.AdminUiState
import java.time.Instant
import java.time.ZonedDateTime

internal data class SayadawEditDraft(
    val id: String? = null,
    val name: String = "",
    val englishSlug: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val featured: Boolean = false
)

internal data class AudioEditDraft(
    val id: String? = null,
    val title: String = "",
    val sayadawId: String = "",
    val categoryId: String = "cat-discourse",
    val audioUrl: String = "",
    val coverUrl: String = "",
    val durationSecText: String = "",
    val format: String = "MP3",
    val mediaType: DhammaMediaType = DhammaMediaType.AUDIO,
    val pageCountText: String = ""
)

internal data class CategoryEditDraft(
    val id: String? = null,
    val name: String = "",
    val description: String = "",
    val sortOrderText: String = "1"
)

internal fun LazyListScope.adminDiscoverTabItems(
    state: AdminUiState,
    isDark: Boolean,
    onDiscoverAll: () -> Unit,
    onFiltersChange: (query: String, sayadaw: String, platform: EventSourcePlatform?, dateFilter: DiscoveryDateFilter) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onVerifyEvent: (String, EventVerificationStatus, String) -> Unit,
    onTogglePin: (DhammaEvent) -> Unit,
    onEditEvent: (DhammaEvent) -> Unit,
    onDeleteEvent: (DhammaEvent) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    item(key = "discover_controls") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "တရားပွဲသစ်များ ရှာဖွေစိစစ်ခြင်း (On-Device Discovery)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                DhammaSearchBar(
                    value = state.discoverQuery,
                    onValueChange = { q ->
                        onFiltersChange(q, state.discoverSayadawFilter, state.discoverPlatformFilter, state.discoverDateFilter)
                    },
                    onSubmit = { onSubmitQuery(state.discoverQuery) },
                    placeholder = "တရားပွဲ၊ ဆရာတော် သို့မဟုတ် မြို့နယ် ရှာရန်...",
                    testTag = "admin_discover_search_input"
                )
                OutlinedTextField(
                    value = state.discoverSayadawFilter,
                    onValueChange = { s ->
                        onFiltersChange(state.discoverQuery, s, state.discoverPlatformFilter, state.discoverDateFilter)
                    },
                    label = { Text("ဆရာတော်အမည်ဖြင့် စစ်ထုတ်ရန် (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "plat_all") {
                        FilterChipPill(
                            label = "Platform အားလုံး",
                            selected = state.discoverPlatformFilter == null,
                            onClick = {
                                onFiltersChange(state.discoverQuery, state.discoverSayadawFilter, null, state.discoverDateFilter)
                            }
                        )
                    }
                    items(EventSourcePlatform.entries, key = { it.name }) { p ->
                        FilterChipPill(
                            label = p.label,
                            selected = state.discoverPlatformFilter == p,
                            onClick = {
                                onFiltersChange(state.discoverQuery, state.discoverSayadawFilter, p, state.discoverDateFilter)
                            }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DiscoveryDateFilter.entries, key = { it.name }) { df ->
                        FilterChipPill(
                            label = df.label,
                            selected = state.discoverDateFilter == df,
                            onClick = {
                                onFiltersChange(state.discoverQuery, state.discoverSayadawFilter, state.discoverPlatformFilter, df)
                            }
                        )
                    }
                }
                if (state.discoverSearchHistory.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.discoverSearchHistory, key = { it }) { h ->
                            FilterChipPill(
                                label = h,
                                selected = false,
                                onClick = {
                                    onFiltersChange(h, state.discoverSayadawFilter, state.discoverPlatformFilter, state.discoverDateFilter)
                                }
                            )
                        }
                    }
                }
                DhammaRaisedButton(
                    text = "Active Sources အားလုံးမှ ရှာဖွေမည်",
                    icon = Icons.Rounded.Search,
                    enabled = !state.isActionInProgress,
                    useWarmGradient = true,
                    onClick = onDiscoverAll,
                    modifier = Modifier.fillMaxWidth().testTag("admin_discover_run_all_button")
                )
            }
        }
    }

    val nowMs = System.currentTimeMillis()
    val todayDate = ZonedDateTime.now(DhammaEventProcessor.YANGON_ZONE).toLocalDate()
    val weekEndMs = nowMs + 7L * 86_400_000L
    val qExp = BilingualSearchMap.expandSearchQuery(state.discoverQuery)
    val sExp = BilingualSearchMap.expandSearchQuery(state.discoverSayadawFilter)

    val filtered = state.allEvents.filter { evt ->
        val platOk = state.discoverPlatformFilter == null || evt.sourcePlatform == state.discoverPlatformFilter
        val dateOk = when (state.discoverDateFilter) {
            DiscoveryDateFilter.ALL -> true
            DiscoveryDateFilter.TODAY -> evt.startTimeEpochMs > 0L &&
                Instant.ofEpochMilli(evt.startTimeEpochMs).atZone(DhammaEventProcessor.YANGON_ZONE).toLocalDate() == todayDate
            DiscoveryDateFilter.THIS_WEEK -> evt.startTimeEpochMs in nowMs..weekEndMs
            DiscoveryDateFilter.UPCOMING -> evt.startTimeEpochMs > nowMs
        }
        val hay = BilingualSearchMap.normalizeForSearch(
            "${evt.title} ${evt.sayadawName} ${evt.location} ${evt.description} ${evt.sourcePageName}"
        )
        val qOk = qExp.normalized.isEmpty() || BilingualSearchMap.matchesNormalized(qExp, hay, BilingualSearchMap.compactForSearch(hay))
        val sHay = BilingualSearchMap.normalizeForSearch(evt.sayadawName)
        val sOk = sExp.normalized.isEmpty() || BilingualSearchMap.matchesNormalized(sExp, sHay, BilingualSearchMap.compactForSearch(sHay))
        platOk && dateOk && qOk && sOk
    }

    if (filtered.isEmpty()) {
        item(key = "discover_empty") {
            AdminEmptyCard(
                title = "ကိုက်ညီသော တရားပွဲ မတွေ့ရှိသေးပါ",
                subtitle = "Sources Tab တွင် YouTube / Website RSS Source ထည့်သွင်းပြီး Scan ပြုလုပ်နိုင်ပါသည်။"
            )
        }
    } else {
        items(filtered, key = { "disc_${it.id}" }) { evt ->
            AdminEventCard(
                event = evt,
                isDark = isDark,
                enabled = !state.isActionInProgress,
                onApprove = { onVerifyEvent(evt.id, EventVerificationStatus.VERIFIED, "Verified from Discover") },
                onReject = { onVerifyEvent(evt.id, EventVerificationStatus.REJECTED, "Rejected from Discover") },
                onHide = { onVerifyEvent(evt.id, EventVerificationStatus.HIDDEN, "Hidden from Discover") },
                onTogglePin = { onTogglePin(evt) },
                onEdit = { onEditEvent(evt) },
                onDelete = { onDeleteEvent(evt) },
                onOpenUrl = onOpenUrl
            )
        }
    }
}

internal fun LazyListScope.adminSayadawsTabItems(
    state: AdminUiState,
    onCreateNew: () -> Unit,
    onEditSayadaw: (Teacher) -> Unit,
    onDeleteSayadaw: (Teacher) -> Unit,
    onSearchChange: (String) -> Unit
) {
    item(key = "sayadaw_header") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ဆရာတော်များ စီမံရန် (${state.sayadaws.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    DhammaRaisedButton(
                        text = "ဆရာတော်အသစ်",
                        icon = Icons.Rounded.Add,
                        onClick = onCreateNew,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("admin_add_sayadaw_button")
                    )
                }
                DhammaSearchBar(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = "ဆရာတော်အမည် ရှာရန်..."
                )
            }
        }
    }

    val q = BilingualSearchMap.expandSearchQuery(state.searchQuery)
    val itemsList = if (q.normalized.isEmpty()) state.sayadaws else state.sayadaws.filter { t ->
        val hay = BilingualSearchMap.normalizeForSearch("${t.name} ${t.englishSlug} ${t.bio}")
        BilingualSearchMap.matchesNormalized(q, hay, BilingualSearchMap.compactForSearch(hay))
    }

    if (itemsList.isEmpty()) {
        item(key = "sayadaw_empty") {
            AdminEmptyCard("ဆရာတော်စာရင်း မရှိပါ", "\"ဆရာတော်အသစ်\" ခလုတ်ဖြင့် ထည့်သွင်းနိုင်ပါသည်။")
        }
    } else {
        items(itemsList.take(120), key = { it.id }) { t ->
            DhammaEmbossedCard(shapeRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(t.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${t.englishSlug.ifBlank { t.id }} · တရား ${t.audioCount} ပုဒ်${if (t.featured) " · Featured" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = { onEditSayadaw(t) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Sayadaw", tint = DeepTealPrimary)
                        }
                        IconButton(onClick = { onDeleteSayadaw(t) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Sayadaw", tint = DangerCrimson)
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminAudiosTabItems(
    state: AdminUiState,
    selectedMediaType: DhammaMediaType? = null,
    onSelectMediaType: (DhammaMediaType?) -> Unit = {},
    onCreateNew: () -> Unit,
    onEditAudio: (DhammaAudio) -> Unit,
    onDeleteAudio: (DhammaAudio) -> Unit,
    onSearchChange: (String) -> Unit
) {
    item(key = "audio_header") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "မီဒီယာဖိုင်များ စီမံရန် (${state.audios.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    DhammaRaisedButton(
                        text = "မီဒီယာအသစ်",
                        icon = Icons.Rounded.Add,
                        onClick = onCreateNew,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("admin_add_audio_button")
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChipPill(
                            label = "အားလုံး",
                            selected = selectedMediaType == null,
                            onClick = { onSelectMediaType(null) }
                        )
                    }
                    items(DhammaMediaType.entries, key = { it.name }) { type ->
                        val typeLabel = when (type) {
                            DhammaMediaType.AUDIO -> "အသံ (Audio)"
                            DhammaMediaType.VIDEO -> "ဗီဒီယို (Video)"
                            DhammaMediaType.PDF -> "စာအုပ် (PDF)"
                        }
                        FilterChipPill(
                            label = typeLabel,
                            selected = selectedMediaType == type,
                            onClick = { onSelectMediaType(type) }
                        )
                    }
                }
                DhammaSearchBar(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = "တရားခေါင်းစဉ် သို့မဟုတ် ဆရာတော် ရှာရန်..."
                )
            }
        }
    }

    val q = BilingualSearchMap.expandSearchQuery(state.searchQuery)
    val filteredByType = if (selectedMediaType == null) state.audios else state.audios.filter { it.mediaType == selectedMediaType }
    val list = if (q.normalized.isEmpty()) filteredByType else filteredByType.filter { a ->
        val hay = BilingualSearchMap.normalizeForSearch("${a.title} ${a.teacherName} ${a.categoryName} ${a.mediaType.name}")
        BilingualSearchMap.matchesNormalized(q, hay, BilingualSearchMap.compactForSearch(hay))
    }

    if (list.isEmpty()) {
        item(key = "audio_empty") {
            AdminEmptyCard("မီဒီယာဖိုင် မရှိပါ", "\"မီဒီယာအသစ်\" ခလုတ်ဖြင့် ထည့်သွင်းနိုင်ပါသည်။")
        }
    } else {
        items(list.take(120), key = { it.id }) { a ->
            DhammaEmbossedCard(shapeRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(a.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        val extra = if (a.mediaType == DhammaMediaType.PDF && a.pageCount > 0) " · ${a.pageCount} မျက်နှာ" else ""
                        Text(
                            text = "[${a.mediaType.name}] ${a.teacherName} · ${a.categoryName} · ${a.format}$extra",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = { onEditAudio(a) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Media", tint = DeepTealPrimary)
                        }
                        IconButton(onClick = { onDeleteAudio(a) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Media", tint = DangerCrimson)
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminCategoriesTabItems(
    state: AdminUiState,
    onCreateNew: () -> Unit,
    onEditCategory: (DhammaCategory) -> Unit,
    onDeleteCategory: (DhammaCategory) -> Unit
) {
    item(key = "cat_header") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "တရားအမျိုးအစားများ (${state.categories.size})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                DhammaRaisedButton(
                    text = "ကဏ္ဍအသစ်",
                    icon = Icons.Rounded.Add,
                    onClick = onCreateNew,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("admin_add_category_button")
                )
            }
        }
    }

    if (state.categories.isEmpty()) {
        item(key = "cat_empty") {
            AdminEmptyCard("ကဏ္ဍ မရှိသေးပါ", "\"ကဏ္ဍအသစ်\" ဖြင့် ထည့်သွင်းနိုင်ပါသည်။")
        }
    } else {
        items(state.categories, key = { it.id }) { cat ->
            DhammaEmbossedCard(shapeRadius = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${cat.sortOrder}. ${cat.name}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text(
                            text = "${cat.description} (${cat.audioCount} ပုဒ်)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = { onEditCategory(cat) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit Category", tint = DeepTealPrimary)
                        }
                        IconButton(onClick = { onDeleteCategory(cat) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Category", tint = DangerCrimson)
                        }
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminSourcesTabItems(
    state: AdminUiState,
    onOpenAddSource: () -> Unit,
    onRetrySource: (String) -> Unit,
    onToggleSourceActive: (String, Boolean) -> Unit,
    onDeleteSource: (String) -> Unit
) {
    item(key = "sources_header") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YouTube / Website RSS Sources (${state.sources.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    DhammaRaisedButton(
                        text = "Source အသစ်",
                        icon = Icons.Rounded.Add,
                        onClick = onOpenAddSource,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("admin_add_source_button")
                    )
                }
                Text(
                    text = "YouTube Channel ID (UC...) နှင့် Website RSS/Schema.org Page များကို API Key မလိုဘဲ APK အတွင်းမှ တိုက်ရိုက် Scan လုပ်နိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (state.sources.isEmpty()) {
        item(key = "sources_empty") {
            AdminEmptyCard(
                title = "Event Source မရှိသေးပါ",
                subtitle = "\"Source အသစ်\" ကိုနှိပ်ပြီး YouTube Channel သို့မဟုတ် Website RSS Feed ထည့်သွင်းပါ။"
            )
        }
    } else {
        items(state.sources, key = { it.id }) { src ->
            DhammaEmbossedCard(shapeRadius = 16.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(src.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = "${src.platform.label} · ${src.feedOrPageUrl.ifBlank { src.channelOrPageId }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = src.active,
                            onCheckedChange = { onToggleSourceActive(src.id, it) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeColor = when (src.lastStatus) {
                            "ERROR" -> DangerCrimson
                            "SUCCESS" -> EmeraldAccent
                            else -> DeepTealPrimary
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (src.lastPolledAt > 0L) {
                                    "${src.lastStatus} · ${DhammaEventProcessor.formatMyanmarDateTime(src.lastPolledAt)}"
                                } else src.lastStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            DhammaEmbossedSecondaryButton(
                                text = "Retry Scan",
                                icon = Icons.Rounded.Refresh,
                                enabled = !state.isActionInProgress,
                                onClick = { onRetrySource(src.id) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("admin_retry_source_${src.id}")
                            )
                            IconButton(onClick = { onDeleteSource(src.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Source", tint = DangerCrimson)
                            }
                        }
                    }

                    if (src.lastErrorMessage.isNotBlank()) {
                        Text(
                            text = "Error: ${src.lastErrorMessage}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerCrimson
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminHistoryTabItems(
    state: AdminUiState,
    showAudits: Boolean,
    onToggleView: (Boolean) -> Unit,
    onRetrySource: (String) -> Unit
) {
    item(key = "history_toggle") {
        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChipPill(
                    label = "Discovery Logs (${state.logs.size})",
                    selected = !showAudits,
                    onClick = { onToggleView(false) },
                    modifier = Modifier.weight(1f)
                )
                FilterChipPill(
                    label = "Admin Audit Trail (${state.auditLogs.size})",
                    selected = showAudits,
                    onClick = { onToggleView(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (!showAudits) {
        if (state.logs.isEmpty()) {
            item(key = "logs_empty") {
                AdminEmptyCard("Discovery မှတ်တမ်း မရှိသေးပါ", "Discover သို့မဟုတ် Sources မှ Scan လုပ်ပါက မှတ်တမ်းပေါ်လာပါမည်။")
            }
        } else {
            items(state.logs, key = { it.id }) { log ->
                DhammaEmbossedCard(shapeRadius = 16.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.sourceName.ifBlank { log.sourceId }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(
                                text = log.status,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (log.status == "ERROR") DangerCrimson else EmeraldAccent
                            )
                        }
                        Text(
                            text = "တွေ့ရှိ ${log.fetchedCount} · အသစ် ${log.insertedCount} · ထပ်နေ ${log.dedupedCount} · ${DhammaEventProcessor.formatMyanmarDateTime(log.ranAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (log.errorMessage.isNotBlank()) {
                            Text(log.errorMessage, style = MaterialTheme.typography.labelSmall, color = DangerCrimson)
                            DhammaEmbossedSecondaryButton(
                                text = "Retry",
                                icon = Icons.Rounded.Refresh,
                                onClick = { onRetrySource(log.sourceId) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    } else {
        if (state.auditLogs.isEmpty()) {
            item(key = "audits_empty") {
                AdminEmptyCard("Audit မှတ်တမ်း မရှိသေးပါ", "တရားပွဲ Approve/Reject/Edit/Delete ပြုလုပ်မှုများကို မှတ်တမ်းတင်ထားပါမည်။")
            }
        } else {
            items(state.auditLogs, key = { it.id }) { a ->
                DhammaEmbossedCard(shapeRadius = 16.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${a.actionType}: ${a.previousStatus} → ${a.newStatus}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(a.adminActor, style = MaterialTheme.typography.labelSmall, color = DeepTealPrimary)
                        }
                        if (a.note.isNotBlank()) {
                            Text(a.note, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = DhammaEventProcessor.formatMyanmarDateTime(a.verifiedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

internal fun LazyListScope.adminBackupTabItems(
    state: AdminUiState,
    onExportFile: () -> Unit,
    onImportFile: () -> Unit,
    onGeneratePreview: () -> Unit,
    onValidateJson: (String) -> Unit,
    onRestoreJson: (String) -> Unit
) {
    item(key = "backup_controls") {
        var manualJson by remember(state.backupJsonPreview) { mutableStateOf(state.backupJsonPreview) }

        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Backup & Restore (SHA-256 Verified JSON)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Admin Events, Sources နှင့် Logs များကို .json ဖိုင်အဖြစ် Export/Restore လုပ်နိုင်ပါသည်။ Admin Password Hash နှင့် သုံးစွဲသူ၏ Favorites/Downloads များကို ထိခိုက်မှုမရှိပါ။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DhammaRaisedButton(
                        text = "Export .json ဖိုင်",
                        icon = Icons.Rounded.Backup,
                        onClick = onExportFile,
                        modifier = Modifier.weight(1f).testTag("admin_backup_export_file_button")
                    )
                    DhammaEmbossedSecondaryButton(
                        text = "Import .json ဖိုင်",
                        icon = Icons.Rounded.Restore,
                        onClick = onImportFile,
                        modifier = Modifier.weight(1f).testTag("admin_backup_import_file_button")
                    )
                }

                DhammaEmbossedSecondaryButton(
                    text = "JSON Preview ထုတ်ကြည့်ရန်",
                    icon = Icons.Rounded.History,
                    onClick = onGeneratePreview,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = manualJson,
                    onValueChange = { manualJson = it },
                    label = { Text("Backup JSON စာသား (စစ်ဆေး/Restore ပြုလုပ်ရန်)") },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                state.lastBackupSummary?.let { sum ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = (if (sum.valid) EmeraldAccent else DangerCrimson).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, (if (sum.valid) EmeraldAccent else DangerCrimson).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (sum.valid) {
                                "SHA-256 မှန်ကန်ပါသည် — Events: ${sum.eventCount}, Sources: ${sum.sourceCount}, Logs: ${sum.logCount}, Audits: ${sum.auditCount}"
                            } else {
                                "စစ်ဆေးမှု မအောင်မြင်ပါ: ${sum.errorMessage}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DhammaEmbossedSecondaryButton(
                        text = "SHA-256 စစ်ဆေးရန်",
                        icon = Icons.Rounded.VerifiedUser,
                        enabled = manualJson.isNotBlank(),
                        onClick = { onValidateJson(manualJson) },
                        modifier = Modifier.weight(1f)
                    )
                    DhammaRaisedButton(
                        text = "Restore သွင်းမည်",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = manualJson.isNotBlank() && !state.isActionInProgress,
                        onClick = { onRestoreJson(manualJson) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.adminSettingsTabItems(
    state: AdminUiState,
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit,
    onUpdatePreferences: (timeoutMinutes: Int, optionalSyncUrl: String) -> Unit,
    onLogout: () -> Unit
) {
    item(key = "settings_account_security") {
        var currPass by remember { mutableStateOf("") }
        var nextPass by remember { mutableStateOf("") }
        var confirmPass by remember { mutableStateOf("") }

        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Admin Account & Password ပြောင်းလဲရန်",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                state.accountSummary?.let { acc ->
                    Text(
                        text = "Admin: ${acc.username} (${acc.role}) · Standalone Local Account",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepTealPrimary
                    )
                }

                OutlinedTextField(
                    value = currPass,
                    onValueChange = { currPass = it },
                    label = { Text("လက်ရှိ Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nextPass,
                    onValueChange = { nextPass = it },
                    label = { Text("Password အသစ် (အနည်းဆုံး ၈ လုံး)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPass,
                    onValueChange = { confirmPass = it },
                    label = { Text("Password အသစ် ထပ်မံအတည်ပြုပါ") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )

                DhammaRaisedButton(
                    text = "Password ပြောင်းလဲပြီး Recovery Code အသစ်ထုတ်ရန်",
                    icon = Icons.Rounded.Key,
                    enabled = currPass.isNotBlank() && nextPass.length >= 8 && nextPass == confirmPass && !state.isActionInProgress,
                    onClick = {
                        onChangePassword(currPass, nextPass)
                        currPass = ""
                        nextPass = ""
                        confirmPass = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    item(key = "settings_session_and_sync") {
        var timeoutText by remember(state.session?.sessionTimeoutMinutes) {
            mutableStateOf((state.session?.sessionTimeoutMinutes ?: 30).toString())
        }
        var optionalSyncUrl by remember(state.session?.optionalSyncEndpointUrl) {
            mutableStateOf(state.session?.optionalSyncEndpointUrl.orEmpty())
        }

        DhammaEmbossedCard(shapeRadius = 18.dp) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Session Timeout & Optional Verified Feed Sync",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Website ကို မလိုအပ်ပါ။ ဖုန်းအများအပြားသို့ Verified Events မျှဝေလိုမှသာ ကိုယ်ပိုင် HTTPS JSON Feed URL (Optional) ထည့်သွင်းနိုင်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = timeoutText,
                    onValueChange = { ch -> timeoutText = ch.filter { it.isDigit() }.take(4) },
                    label = { Text("Admin Session Timeout (မိနစ် — 5 မှ 1440)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = optionalSyncUrl,
                    onValueChange = { optionalSyncUrl = it },
                    label = { Text("Optional Custom HTTPS Events JSON URL (အလွတ်ထားနိုင်)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                DhammaRaisedButton(
                    text = "Admin Settings သိမ်းဆည်းမည်",
                    icon = Icons.Rounded.Save,
                    enabled = !state.isActionInProgress,
                    onClick = {
                        onUpdatePreferences(timeoutText.toIntOrNull() ?: 30, optionalSyncUrl.trim())
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                DhammaEmbossedSecondaryButton(
                    text = "Admin Dashboard မှ Logout ထွက်မည်",
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    iconTint = DangerCrimson,
                    textColor = DangerCrimson,
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth().testTag("admin_settings_logout_button")
                )
            }
        }
    }
}

@Composable
internal fun AdminSayadawEditorDialog(
    initial: SayadawEditDraft,
    onDismiss: () -> Unit,
    onSave: (SayadawEditDraft) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var englishSlug by remember(initial) { mutableStateOf(initial.englishSlug) }
    var photoUrl by remember(initial) { mutableStateOf(initial.photoUrl) }
    var bio by remember(initial) { mutableStateOf(initial.bio) }
    var featured by remember(initial) { mutableStateOf(initial.featured) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial.id == null) "ဆရာတော်အသစ် ထည့်ရန်" else "ဆရာတော်အချက်အလက် ပြင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ဆရာတော်အမည် *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = englishSlug,
                    onValueChange = { englishSlug = it },
                    label = { Text("English Name / Search Slug") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = photoUrl,
                    onValueChange = { photoUrl = it },
                    label = { Text("Photo URL (HTTPS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("ထေရုပ္ပတ္တိ / Bio") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured Sayadaw")
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "သိမ်းဆည်းမည်",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            englishSlug = englishSlug.trim(),
                            photoUrl = photoUrl.trim(),
                            bio = bio.trim(),
                            featured = featured
                        )
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ပိတ်ရန်") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdminAudioEditorDialog(
    initial: AudioEditDraft,
    sayadaws: List<Teacher>,
    categories: List<DhammaCategory>,
    onDismiss: () -> Unit,
    onSave: (AudioEditDraft) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var sayadawId by remember(initial) { mutableStateOf(initial.sayadawId.ifBlank { sayadaws.firstOrNull()?.id.orEmpty() }) }
    var categoryId by remember(initial) { mutableStateOf(initial.categoryId.ifBlank { categories.firstOrNull()?.id ?: "cat-discourse" }) }
    var audioUrl by remember(initial) { mutableStateOf(initial.audioUrl) }
    var coverUrl by remember(initial) { mutableStateOf(initial.coverUrl) }
    var durationSecText by remember(initial) { mutableStateOf(initial.durationSecText) }
    var format by remember(initial) { mutableStateOf(initial.format) }
    var mediaType by remember(initial) { mutableStateOf(initial.mediaType) }
    var pageCountText by remember(initial) { mutableStateOf(initial.pageCountText) }
    var sayadawMenu by remember { mutableStateOf(false) }
    var catMenu by remember { mutableStateOf(false) }

    val selectedSayadawName = sayadaws.firstOrNull { it.id == sayadawId }?.name ?: "ဆရာတော် ရွေးချယ်ပါ"
    val selectedCatName = categories.firstOrNull { it.id == categoryId }?.name ?: categoryId

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial.id == null) "မီဒီယာဖိုင်အသစ် ထည့်ရန်" else "မီဒီယာဖိုင် ပြင်ရန်") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "အမျိုးအစား (Media Type)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    DhammaMediaType.entries.forEach { t ->
                        FilterChipPill(
                            label = when (t) {
                                DhammaMediaType.AUDIO -> "Audio"
                                DhammaMediaType.VIDEO -> "Video"
                                DhammaMediaType.PDF -> "PDF"
                            },
                            selected = mediaType == t,
                            onClick = {
                                mediaType = t
                                if (format in listOf("MP3", "MP4", "PDF", "")) {
                                    format = when (t) {
                                        DhammaMediaType.AUDIO -> "MP3"
                                        DhammaMediaType.VIDEO -> "MP4"
                                        DhammaMediaType.PDF -> "PDF"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ခေါင်းစဉ် / စာအုပ်အမည် *") },
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = sayadawMenu, onExpandedChange = { sayadawMenu = it }) {
                    OutlinedTextField(
                        value = selectedSayadawName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ဆရာတော် *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sayadawMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = sayadawMenu, onDismissRequest = { sayadawMenu = false }) {
                        sayadaws.take(40).forEach { s ->
                            DropdownMenuItem(
                                text = { Text(s.name) },
                                onClick = {
                                    sayadawId = s.id
                                    sayadawMenu = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(expanded = catMenu, onExpandedChange = { catMenu = it }) {
                    OutlinedTextField(
                        value = selectedCatName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("ကဏ္ဍအမျိုးအစား *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        categories.forEach { c ->
                            DropdownMenuItem(
                                text = { Text(c.name) },
                                onClick = {
                                    categoryId = c.id
                                    catMenu = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = audioUrl,
                    onValueChange = { audioUrl = it },
                    label = { Text("HTTPS Media URL (.mp3 / .mp4 / .pdf) *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = coverUrl,
                    onValueChange = { coverUrl = it },
                    label = { Text("Cover / Thumbnail Image URL (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (mediaType == DhammaMediaType.PDF) {
                        OutlinedTextField(
                            value = pageCountText,
                            onValueChange = { ch -> pageCountText = ch.filter { it.isDigit() } },
                            label = { Text("စာမျက်နှာ (Pages)") },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        OutlinedTextField(
                            value = durationSecText,
                            onValueChange = { ch -> durationSecText = ch.filter { it.isDigit() } },
                            label = { Text("Duration (Sec)") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = format,
                        onValueChange = { format = it },
                        label = { Text("Format") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "သိမ်းဆည်းမည်",
                enabled = title.isNotBlank() && sayadawId.isNotBlank() && audioUrl.isNotBlank(),
                onClick = {
                    val defaultFmt = when (mediaType) {
                        DhammaMediaType.AUDIO -> "MP3"
                        DhammaMediaType.VIDEO -> "MP4"
                        DhammaMediaType.PDF -> "PDF"
                    }
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            sayadawId = sayadawId,
                            categoryId = categoryId,
                            audioUrl = audioUrl.trim(),
                            coverUrl = coverUrl.trim(),
                            durationSecText = if (mediaType == DhammaMediaType.PDF) "0" else durationSecText,
                            format = format.trim().ifBlank { defaultFmt },
                            mediaType = mediaType,
                            pageCountText = if (mediaType == DhammaMediaType.PDF) pageCountText else ""
                        )
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ပိတ်ရန်") } }
    )
}

@Composable
internal fun AdminCategoryEditorDialog(
    initial: CategoryEditDraft,
    onDismiss: () -> Unit,
    onSave: (CategoryEditDraft) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.name) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var sortOrderText by remember(initial) { mutableStateOf(initial.sortOrderText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (initial.id == null) "ကဏ္ဍအသစ် ထည့်ရန်" else "ကဏ္ဍ ပြင်ဆင်ရန်") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ကဏ္ဍအမည် *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("ဖော်ပြချက်") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sortOrderText,
                    onValueChange = { ch -> sortOrderText = ch.filter { it.isDigit() }.take(3) },
                    label = { Text("စဉ်နံပါတ် (Sort Order)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "သိမ်းဆည်းမည်",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            description = description.trim(),
                            sortOrderText = sortOrderText.ifBlank { "99" }
                        )
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ပိတ်ရန်") } }
    )
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) DeepTealPrimary else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .heightIn(min = 42.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
