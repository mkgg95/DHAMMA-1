package com.dhammaaudiopro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.model.AdminTab
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DhammaMediaType
import com.dhammaaudiopro.data.model.DiscoveryDateFilter
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.model.EventVerificationStatus
import com.dhammaaudiopro.data.remote.BilingualSearchMap
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.theme.ClayOrangeAccent
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.viewmodel.AdminUiState
import java.time.Instant
import java.time.ZonedDateTime

@Composable
fun AdminDashboardScreen(
    state: AdminUiState,
    onClose: () -> Unit,
    onCreatePrimaryAdmin: (username: String, password: String, timeoutMinutes: Int) -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onRecoverPassword: (username: String, recoveryCode: String, newPassword: String) -> Unit,
    onDismissRecoveryCode: () -> Unit,
    onLogout: () -> Unit,
    onSelectTab: (AdminTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onDiscover: () -> Unit,
    onDiscoverFiltersChange: (query: String, sayadaw: String, platform: EventSourcePlatform?, dateFilter: DiscoveryDateFilter) -> Unit,
    onSubmitDiscoverQuery: (String) -> Unit,
    onVerifyEvent: (eventId: String, status: EventVerificationStatus, note: String) -> Unit,
    onToggleEventPin: (DhammaEvent) -> Unit,
    onSaveEvent: (AdminEventDraft) -> Unit,
    onDeleteEvent: (eventId: String) -> Unit,
    onAddSource: (name: String, platform: EventSourcePlatform, channelOrPageId: String, feedOrPageUrl: String, keywordsFilter: String) -> Unit,
    onRetrySource: (sourceId: String) -> Unit,
    onToggleSourceActive: (sourceId: String, active: Boolean) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onSaveSayadaw: (id: String?, name: String, englishSlug: String, photoUrl: String, bio: String, featured: Boolean) -> Unit,
    onDeleteSayadaw: (sayadawId: String) -> Unit,
    onSaveAudio: (id: String?, title: String, sayadawId: String, categoryId: String, audioUrl: String, coverUrl: String, durationSec: Int, format: String, mediaType: DhammaMediaType, pageCount: Int) -> Unit,
    onDeleteAudio: (audioId: String) -> Unit,
    onSaveCategory: (id: String?, name: String, description: String, sortOrder: Int) -> Unit,
    onDeleteCategory: (categoryId: String) -> Unit,
    onExportBackupFile: () -> Unit,
    onImportBackupFile: () -> Unit,
    onGenerateBackupPreview: () -> Unit,
    onValidateBackupJson: (String) -> Unit,
    onRestoreBackupJson: (String) -> Unit,
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit,
    onUpdatePreferences: (timeoutMinutes: Int, optionalSyncUrl: String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    BackHandler { onClose() }

    val session = state.session
    var editingDraft by remember { mutableStateOf<AdminEventDraft?>(null) }
    var deleteCandidate by remember { mutableStateOf<DhammaEvent?>(null) }
    var addSourceOpen by remember { mutableStateOf(false) }
    var sayadawDraft by remember { mutableStateOf<SayadawEditDraft?>(null) }
    var audioDraft by remember { mutableStateOf<AudioEditDraft?>(null) }
    var categoryDraft by remember { mutableStateOf<CategoryEditDraft?>(null) }
    var showAuditHistory by remember { mutableStateOf(false) }
    var adminAudioTypeFilter by remember { mutableStateOf<DhammaMediaType?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("admin_dashboard_root")
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                AnimatedActionIconTile(
                    onClick = onClose,
                    modifier = Modifier.testTag("admin_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "ပိတ်ရန်",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DHAMMA STANDALONE ADMIN",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            session != null -> "${session.username} (${session.role}) · Local Room DB"
                            state.needsInitialSetup -> "ပထမဆုံး Admin Account သတ်မှတ်ရန်"
                            else -> "Offline Standalone Admin Login"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (session != null) EmeraldAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (session != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedActionIconTile(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("admin_refresh_button")
                    ) {
                        if (state.isRefreshing || state.isActionInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "ပြန်လည်စစ်ဆေးရန်",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    AnimatedActionIconTile(
                        onClick = onLogout,
                        modifier = Modifier.testTag("admin_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "Admin ထွက်ရန်",
                            tint = DangerCrimson,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        if (session == null) {
            AdminAuthGate(
                state = state,
                onCreatePrimaryAdmin = onCreatePrimaryAdmin,
                onLogin = onLogin,
                onRecoverPassword = onRecoverPassword
            )
        } else {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "admin_actions_bar") {
                    DhammaEmbossedCard(shapeRadius = 18.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DhammaRaisedButton(
                                    text = "တရားပွဲသစ် ရှာဖွေရန်",
                                    icon = Icons.Rounded.Search,
                                    enabled = !state.isActionInProgress,
                                    useWarmGradient = true,
                                    onClick = onDiscover,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("admin_discover_button")
                                )
                                DhammaEmbossedSecondaryButton(
                                    text = "ပွဲအသစ်",
                                    icon = Icons.Rounded.Add,
                                    enabled = !state.isActionInProgress,
                                    onClick = { editingDraft = AdminEventDraft(verificationStatus = EventVerificationStatus.VERIFIED) },
                                    modifier = Modifier.testTag("admin_create_event_button")
                                )
                            }

                            if (!state.statusBanner.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = DeepTealPrimary.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, DeepTealPrimary.copy(alpha = 0.28f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_status_banner")
                                ) {
                                    Text(
                                        text = state.statusBanner,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "admin_tabs_14") {
                    val counts = mapOf(
                        AdminTab.OVERVIEW to state.totalEventsCount,
                        AdminTab.ALL_EVENTS to state.totalEventsCount,
                        AdminTab.PENDING to state.pendingEvents.size,
                        AdminTab.VERIFIED to state.verifiedEvents.size,
                        AdminTab.REJECTED to state.rejectedEvents.size,
                        AdminTab.HIDDEN to state.hiddenEvents.size,
                        AdminTab.DISCOVER to state.pendingEvents.size,
                        AdminTab.SAYADAWS to state.sayadaws.size,
                        AdminTab.AUDIOS to state.audios.size,
                        AdminTab.CATEGORIES to state.categories.size,
                        AdminTab.SOURCES to state.sources.size,
                        AdminTab.HISTORY to (state.logs.size + state.auditLogs.size)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AdminTab.entries, key = { it.name }) { tab ->
                            val selected = tab == state.activeTab
                            val count = counts[tab]
                            val shape = RoundedCornerShape(14.dp)
                            Surface(
                                shape = shape,
                                color = if (selected) DeepTealPrimary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .clickable { onSelectTab(tab) }
                                    .testTag("admin_tab_${tab.name.lowercase()}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (count != null) "${tab.label} ($count)" else tab.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                when (state.activeTab) {
                    AdminTab.OVERVIEW -> {
                        item(key = "admin_overview_kpis") {
                            AdminOverviewPanel(
                                state = state,
                                onSelectTab = onSelectTab,
                                onCreateNewEvent = { editingDraft = AdminEventDraft(verificationStatus = EventVerificationStatus.VERIFIED) }
                            )
                        }
                    }

                    AdminTab.ALL_EVENTS, AdminTab.PENDING, AdminTab.VERIFIED, AdminTab.REJECTED, AdminTab.HIDDEN -> {
                        item(key = "admin_event_search") {
                            DhammaSearchBar(
                                value = state.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = "တရားပွဲအမည်၊ ဆရာတော် သို့မဟုတ် နေရာ စစ်ထုတ်ရန်...",
                                testTag = "admin_event_search_input"
                            )
                        }

                        val rawList = when (state.activeTab) {
                            AdminTab.ALL_EVENTS -> state.allEvents
                            AdminTab.PENDING -> state.pendingEvents
                            AdminTab.VERIFIED -> state.verifiedEvents
                            AdminTab.REJECTED -> state.rejectedEvents
                            AdminTab.HIDDEN -> state.hiddenEvents
                            else -> emptyList()
                        }
                        val q = BilingualSearchMap.expandSearchQuery(state.searchQuery)
                        val list = if (q.normalized.isEmpty()) rawList else rawList.filter { e ->
                            val hay = BilingualSearchMap.normalizeForSearch(
                                "${e.title} ${e.sayadawName} ${e.location} ${e.sourcePageName} ${e.categoryName}"
                            )
                            BilingualSearchMap.matchesNormalized(q, hay, BilingualSearchMap.compactForSearch(hay))
                        }

                        if (list.isEmpty()) {
                            item(key = "admin_events_empty") {
                                AdminEmptyCard(
                                    title = "${state.activeTab.label} တရားပွဲ မရှိသေးပါ",
                                    subtitle = "\"တရားပွဲသစ် ရှာဖွေရန်\" သို့မဟုတ် \"ပွဲအသစ်\" ဖြင့် ထည့်သွင်းနိုင်ပါသည်။"
                                )
                            }
                        } else {
                            items(list, key = { it.id }) { evt ->
                                AdminEventCard(
                                    event = evt,
                                    isDark = isDark,
                                    enabled = !state.isActionInProgress,
                                    onApprove = { onVerifyEvent(evt.id, EventVerificationStatus.VERIFIED, "Verified in Android Admin") },
                                    onReject = { onVerifyEvent(evt.id, EventVerificationStatus.REJECTED, "Rejected in Android Admin") },
                                    onHide = { onVerifyEvent(evt.id, EventVerificationStatus.HIDDEN, "Hidden in Android Admin") },
                                    onTogglePin = { onToggleEventPin(evt) },
                                    onEdit = { editingDraft = evt.toDraft() },
                                    onDelete = { deleteCandidate = evt },
                                    onOpenUrl = onOpenUrl
                                )
                            }
                        }
                    }

                    AdminTab.DISCOVER -> adminDiscoverTabItems(
                        state = state,
                        isDark = isDark,
                        onDiscoverAll = onDiscover,
                        onFiltersChange = onDiscoverFiltersChange,
                        onSubmitQuery = onSubmitDiscoverQuery,
                        onVerifyEvent = onVerifyEvent,
                        onTogglePin = onToggleEventPin,
                        onEditEvent = { evt -> editingDraft = evt.toDraft() },
                        onDeleteEvent = { evt -> deleteCandidate = evt },
                        onOpenUrl = onOpenUrl
                    )

                    AdminTab.SAYADAWS -> adminSayadawsTabItems(
                        state = state,
                        onCreateNew = { sayadawDraft = SayadawEditDraft() },
                        onEditSayadaw = { t ->
                            sayadawDraft = SayadawEditDraft(
                                id = t.id,
                                name = t.name,
                                englishSlug = t.englishSlug,
                                photoUrl = t.photoUrl,
                                bio = t.bio,
                                featured = t.featured
                            )
                        },
                        onDeleteSayadaw = { t -> onDeleteSayadaw(t.id) },
                        onSearchChange = onSearchQueryChange
                    )

                    AdminTab.AUDIOS -> adminAudiosTabItems(
                        state = state,
                        selectedMediaType = adminAudioTypeFilter,
                        onSelectMediaType = { adminAudioTypeFilter = it },
                        onCreateNew = {
                            val defaultType = adminAudioTypeFilter ?: DhammaMediaType.AUDIO
                            val defaultFmt = when (defaultType) {
                                DhammaMediaType.AUDIO -> "MP3"
                                DhammaMediaType.VIDEO -> "MP4"
                                DhammaMediaType.PDF -> "PDF"
                            }
                            audioDraft = AudioEditDraft(
                                sayadawId = state.sayadaws.firstOrNull()?.id.orEmpty(),
                                format = defaultFmt,
                                mediaType = defaultType
                            )
                        },
                        onEditAudio = { a ->
                            audioDraft = AudioEditDraft(
                                id = a.id,
                                title = a.title,
                                sayadawId = a.teacherId,
                                categoryId = a.categoryId,
                                audioUrl = a.audioUrl,
                                coverUrl = a.coverUrl,
                                durationSecText = a.durationSec.takeIf { it > 0 }?.toString().orEmpty(),
                                format = a.format,
                                mediaType = a.mediaType,
                                pageCountText = a.pageCount.takeIf { it > 0 }?.toString().orEmpty()
                            )
                        },
                        onDeleteAudio = { a -> onDeleteAudio(a.id) },
                        onSearchChange = onSearchQueryChange
                    )

                    AdminTab.CATEGORIES -> adminCategoriesTabItems(
                        state = state,
                        onCreateNew = { categoryDraft = CategoryEditDraft(sortOrderText = "${state.categories.size + 1}") },
                        onEditCategory = { c ->
                            categoryDraft = CategoryEditDraft(
                                id = c.id,
                                name = c.name,
                                description = c.description,
                                sortOrderText = c.sortOrder.toString()
                            )
                        },
                        onDeleteCategory = { c -> onDeleteCategory(c.id) }
                    )

                    AdminTab.SOURCES -> adminSourcesTabItems(
                        state = state,
                        onOpenAddSource = { addSourceOpen = true },
                        onRetrySource = onRetrySource,
                        onToggleSourceActive = onToggleSourceActive,
                        onDeleteSource = onDeleteSource
                    )

                    AdminTab.HISTORY -> adminHistoryTabItems(
                        state = state,
                        showAudits = showAuditHistory,
                        onToggleView = { showAuditHistory = it },
                        onRetrySource = onRetrySource
                    )

                    AdminTab.BACKUP -> adminBackupTabItems(
                        state = state,
                        onExportFile = onExportBackupFile,
                        onImportFile = onImportBackupFile,
                        onGeneratePreview = onGenerateBackupPreview,
                        onValidateJson = onValidateBackupJson,
                        onRestoreJson = onRestoreBackupJson
                    )

                    AdminTab.SETTINGS -> adminSettingsTabItems(
                        state = state,
                        onChangePassword = onChangePassword,
                        onUpdatePreferences = onUpdatePreferences,
                        onLogout = onLogout
                    )
                }
            }
        }
    }

    state.oneTimeRecoveryCode?.let { code ->
        AdminRecoveryCodeRevealDialog(
            recoveryCode = code,
            onDismiss = onDismissRecoveryCode
        )
    }

    editingDraft?.let { initialDraft ->
        AdminEventEditorDialog(
            initial = initialDraft,
            onDismiss = { editingDraft = null },
            onSave = { updated ->
                editingDraft = null
                onSaveEvent(updated)
            }
        )
    }

    sayadawDraft?.let { sd ->
        AdminSayadawEditorDialog(
            initial = sd,
            onDismiss = { sayadawDraft = null },
            onSave = { updated ->
                sayadawDraft = null
                onSaveSayadaw(updated.id, updated.name, updated.englishSlug, updated.photoUrl, updated.bio, updated.featured)
            }
        )
    }

    audioDraft?.let { ad ->
        AdminAudioEditorDialog(
            initial = ad,
            sayadaws = state.sayadaws,
            categories = state.categories,
            onDismiss = { audioDraft = null },
            onSave = { updated ->
                audioDraft = null
                onSaveAudio(
                    updated.id,
                    updated.title,
                    updated.sayadawId,
                    updated.categoryId,
                    updated.audioUrl,
                    updated.coverUrl,
                    updated.durationSecText.toIntOrNull() ?: 0,
                    updated.format,
                    updated.mediaType,
                    updated.pageCountText.toIntOrNull() ?: 0
                )
            }
        )
    }

    categoryDraft?.let { cd ->
        AdminCategoryEditorDialog(
            initial = cd,
            onDismiss = { categoryDraft = null },
            onSave = { updated ->
                categoryDraft = null
                onSaveCategory(updated.id, updated.name, updated.description, updated.sortOrderText.toIntOrNull() ?: 99)
            }
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("တရားပွဲ ဖျက်ရန် သေချာပါသလား?", style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    "\"${target.title}\" ကို Database မှ အပြီးတိုင် ဖျက်ပစ်ပါမည်။ Public App ထဲမှလည်း ချက်ချင်း ဖယ်ရှားမည် ဖြစ်ပါသည်။",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "အပြီးတိုင် ဖျက်မည်",
                    isDestructive = true,
                    onClick = {
                        deleteCandidate = null
                        onDeleteEvent(target.id)
                    },
                    modifier = Modifier.testTag("admin_confirm_delete_event")
                )
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("မလုပ်တော့ပါ") }
            }
        )
    }

    if (addSourceOpen) {
        AdminAddSourceDialog(
            onDismiss = { addSourceOpen = false },
            onSubmit = { name, platform, cid, url, kws ->
                addSourceOpen = false
                onAddSource(name, platform, cid, url, kws)
            }
        )
    }
}

@Composable
private fun AdminOverviewPanel(
    state: AdminUiState,
    onSelectTab: (AdminTab) -> Unit,
    onCreateNewEvent: () -> Unit
) {
    val todayDate = ZonedDateTime.now(DhammaEventProcessor.YANGON_ZONE).toLocalDate()
    val discoveredToday = state.allEvents.count {
        it.discoveredAt > 0L && Instant.ofEpochMilli(it.discoveredAt).atZone(DhammaEventProcessor.YANGON_ZONE).toLocalDate() == todayDate
    }
    val activeSources = state.sources.count { it.active }
    val latestPoll = state.sources.maxOfOrNull { it.lastPolledAt } ?: 0L

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DhammaEmbossedCard(shapeRadius = 20.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.Dashboard,
                        tone = BadgeTone.TEAL,
                        size = 42.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text(
                            text = "Dashboard Overview (Standalone APK)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (latestPoll > 0L) {
                                "Last Discovery: ${DhammaEventProcessor.formatMyanmarDateTime(latestPoll)}"
                            } else {
                                "Local Room DB v6 Ready (Website API ချိတ်ဆက်မှု မပါဝင်ပါ)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiTile(
                        label = "စုစုပေါင်း",
                        value = "${state.totalEventsCount}",
                        accent = DeepTealPrimary,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.ALL_EVENTS) }
                    )
                    AdminKpiTile(
                        label = "စိစစ်ရန် (Pending)",
                        value = "${state.pendingEvents.size}",
                        accent = ClayOrangeAccent,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.PENDING) }
                    )
                    AdminKpiTile(
                        label = "အတည်ပြု (Verified)",
                        value = "${state.verifiedEvents.size}",
                        accent = EmeraldAccent,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.VERIFIED) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminKpiTile(
                        label = "ပယ်ချ / ဖျောက်",
                        value = "${state.rejectedEvents.size + state.hiddenEvents.size}",
                        accent = DangerCrimson,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.REJECTED) }
                    )
                    AdminKpiTile(
                        label = "ယနေ့ တွေ့ရှိ",
                        value = "$discoveredToday",
                        accent = DeepTealPrimary,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.DISCOVER) }
                    )
                    AdminKpiTile(
                        label = "Active Sources",
                        value = "$activeSources/${state.sources.size}",
                        accent = EmeraldAccent,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(AdminTab.SOURCES) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DhammaRaisedButton(
                        text = "တရားပွဲသစ် ထည့်ရန်",
                        icon = Icons.Rounded.Event,
                        onClick = onCreateNewEvent,
                        modifier = Modifier.weight(1f)
                    )
                    DhammaEmbossedSecondaryButton(
                        text = "Sources (${state.sources.size})",
                        icon = Icons.Rounded.RssFeed,
                        onClick = { onSelectTab(AdminTab.SOURCES) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun AdminEmptyCard(title: String, subtitle: String) {
    DhammaEmbossedCard(shapeRadius = 18.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun AdminEventCard(
    event: DhammaEvent,
    isDark: Boolean,
    enabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onHide: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val watchUrl = event.liveUrl.ifBlank { event.sourceUrl }
    DhammaEmbossedCard(
        shapeRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_event_card_${event.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeepTealPrimary.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = event.sourcePlatform.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) SageMintAccent else DeepTealPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${event.verificationStatus.name} · ${event.lifecycleStatus.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Row {
                    IconButton(
                        onClick = onTogglePin,
                        enabled = enabled,
                        modifier = Modifier.testTag("admin_pin_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin Event",
                            tint = if (event.pinned) ClayOrangeAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        enabled = enabled,
                        modifier = Modifier.testTag("admin_edit_${event.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = "ပြင်ဆင်ရန်", tint = DeepTealPrimary)
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = enabled,
                        modifier = Modifier.testTag("admin_delete_${event.id}")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "ဖျက်ရန်", tint = DangerCrimson)
                    }
                }
            }

            Text(
                text = event.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${event.sayadawName} · ${event.categoryName} · ${
                    DhammaEventProcessor.formatMyanmarDateTime(
                        event.startTimeEpochMs,
                        event.eventDateText,
                        event.timezoneId
                    )
                }",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (event.location.isNotBlank()) {
                Text(
                    text = "နေရာ: ${event.location}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (watchUrl.isNotBlank()) {
                TextButton(
                    onClick = { onOpenUrl(watchUrl) },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(watchUrl, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (event.verificationStatus != EventVerificationStatus.VERIFIED) {
                    DhammaRaisedButton(
                        text = "အတည်ပြု",
                        icon = Icons.Rounded.CheckCircle,
                        enabled = enabled,
                        onClick = onApprove,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_approve_${event.id}")
                    )
                }
                if (event.verificationStatus != EventVerificationStatus.REJECTED) {
                    DhammaEmbossedSecondaryButton(
                        text = "ပယ်ချ",
                        icon = Icons.Rounded.Close,
                        iconTint = DangerCrimson,
                        textColor = DangerCrimson,
                        enabled = enabled,
                        onClick = onReject,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_reject_${event.id}")
                    )
                }
                if (event.verificationStatus != EventVerificationStatus.HIDDEN) {
                    DhammaEmbossedSecondaryButton(
                        text = "ဖျောက်",
                        icon = Icons.Rounded.VisibilityOff,
                        enabled = enabled,
                        onClick = onHide,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_hide_${event.id}")
                    )
                }
            }
        }
    }
}

private fun DhammaEvent.toDraft() = AdminEventDraft(
    id = id,
    title = title,
    sayadawName = sayadawName,
    sayadawPhotoUrl = sayadawPhotoUrl,
    categoryName = categoryName,
    eventDateText = eventDateText,
    startTimeEpochMs = startTimeEpochMs,
    endTimeEpochMs = endTimeEpochMs,
    location = location,
    organizer = organizer,
    description = description,
    posterUrl = posterUrl,
    sourcePlatform = sourcePlatform,
    sourcePageName = sourcePageName,
    sourceUrl = sourceUrl,
    liveUrl = liveUrl,
    verificationStatus = verificationStatus,
    lifecycleStatus = lifecycleStatus,
    pinned = pinned
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminEventEditorDialog(
    initial: AdminEventDraft,
    onDismiss: () -> Unit,
    onSave: (AdminEventDraft) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var sayadawName by remember(initial) { mutableStateOf(initial.sayadawName) }
    var sayadawPhotoUrl by remember(initial) { mutableStateOf(initial.sayadawPhotoUrl) }
    var categoryName by remember(initial) { mutableStateOf(initial.categoryName) }
    var eventDateText by remember(initial) { mutableStateOf(initial.eventDateText) }
    var location by remember(initial) { mutableStateOf(initial.location) }
    var organizer by remember(initial) { mutableStateOf(initial.organizer) }
    var description by remember(initial) { mutableStateOf(initial.description) }
    var posterUrl by remember(initial) { mutableStateOf(initial.posterUrl) }
    var liveUrl by remember(initial) { mutableStateOf(initial.liveUrl) }
    var sourceUrl by remember(initial) { mutableStateOf(initial.sourceUrl) }
    var platform by remember(initial) { mutableStateOf(initial.sourcePlatform) }
    var lifecycle by remember(initial) { mutableStateOf(initial.lifecycleStatus) }
    var verification by remember(initial) { mutableStateOf(initial.verificationStatus) }
    var pinned by remember(initial) { mutableStateOf(initial.pinned) }

    var platformMenu by remember { mutableStateOf(false) }
    var lifecycleMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (initial.id == null) "တရားပွဲအသစ် ထည့်သွင်းရန်" else "တရားပွဲ ပြင်ဆင်ရန်",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("တရားပွဲ ခေါင်းစဉ် *") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_editor_title")
                )
                OutlinedTextField(
                    value = sayadawName,
                    onValueChange = { sayadawName = it },
                    label = { Text("ဆရာတော်အမည် *") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_editor_sayadaw")
                )
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("တရားအမျိုးအစား (ဥပမာ ဓမ္မသဘင် / ဝိပဿနာ)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventDateText,
                    onValueChange = { eventDateText = it },
                    label = { Text("ရက်စွဲနှင့် အချိန် (ဥပမာ 2026-12-20 7:30 PM)") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_editor_date")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("နေရာ / မြို့နယ်") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = organizer,
                    onValueChange = { organizer = it },
                    label = { Text("ကျင်းပသည့်အဖွဲ့ / ကျောင်းတိုက်") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = liveUrl,
                    onValueChange = { liveUrl = it },
                    label = { Text("Live / Watch URL (HTTPS)") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_editor_live_url")
                )
                OutlinedTextField(
                    value = sourceUrl,
                    onValueChange = { sourceUrl = it },
                    label = { Text("Source URL (HTTPS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = posterUrl,
                    onValueChange = { posterUrl = it },
                    label = { Text("Poster / Banner Photo URL (HTTPS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = sayadawPhotoUrl,
                    onValueChange = { sayadawPhotoUrl = it },
                    label = { Text("Sayadaw Portrait URL (HTTPS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("အသေးစိတ် ဖော်ပြချက်") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                ExposedDropdownMenuBox(expanded = platformMenu, onExpandedChange = { platformMenu = it }) {
                    OutlinedTextField(
                        value = platform.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Source Platform") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = platformMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = platformMenu, onDismissRequest = { platformMenu = false }) {
                        EventSourcePlatform.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.label) },
                                onClick = {
                                    platform = p
                                    platformMenu = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(expanded = lifecycleMenu, onExpandedChange = { lifecycleMenu = it }) {
                    OutlinedTextField(
                        value = lifecycle.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("အခြေအနေ (Lifecycle)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = lifecycleMenu) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = lifecycleMenu, onDismissRequest = { lifecycleMenu = false }) {
                        EventLifecycleStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    lifecycle = st
                                    lifecycleMenu = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ထိပ်ဆုံးတွင် Pin ထားမည်", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("အများပြည်သူထံ ချက်ချင်းပြသ (Verified)", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = verification == EventVerificationStatus.VERIFIED,
                        onCheckedChange = {
                            verification = if (it) EventVerificationStatus.VERIFIED else EventVerificationStatus.PENDING
                        }
                    )
                }
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "သိမ်းဆည်းမည်",
                enabled = title.isNotBlank() && sayadawName.isNotBlank(),
                onClick = {
                    val parsedEpoch = initial.startTimeEpochMs.takeIf { it > 0L }
                        ?: parseDateTextToEpoch(eventDateText)
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            sayadawName = sayadawName.trim(),
                            sayadawPhotoUrl = sayadawPhotoUrl.trim(),
                            categoryName = categoryName.trim().ifBlank { "ဓမ္မသဘင်" },
                            eventDateText = eventDateText.trim(),
                            startTimeEpochMs = parsedEpoch,
                            location = location.trim(),
                            organizer = organizer.trim(),
                            description = description.trim(),
                            posterUrl = posterUrl.trim(),
                            liveUrl = liveUrl.trim(),
                            sourceUrl = sourceUrl.trim().ifBlank { liveUrl.trim() },
                            sourcePlatform = platform,
                            lifecycleStatus = lifecycle,
                            verificationStatus = verification,
                            pinned = pinned
                        )
                    )
                },
                modifier = Modifier.testTag("admin_editor_save_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("ပိတ်ရန်") }
        }
    )
}

private fun parseDateTextToEpoch(raw: String): Long {
    val clean = raw.trim()
    if (clean.isEmpty()) return 0L
    val formats = listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd h:mm a", "yyyy-MM-dd")
    for (pattern in formats) {
        try {
            val fmt = java.time.format.DateTimeFormatter.ofPattern(pattern, java.util.Locale.US)
            return if (pattern == "yyyy-MM-dd") {
                java.time.LocalDate.parse(clean, fmt)
                    .atTime(19, 0)
                    .atZone(DhammaEventProcessor.YANGON_ZONE)
                    .toInstant()
                    .toEpochMilli()
            } else {
                java.time.LocalDateTime.parse(clean, fmt)
                    .atZone(DhammaEventProcessor.YANGON_ZONE)
                    .toInstant()
                    .toEpochMilli()
            }
        } catch (_: Exception) {
        }
    }
    return 0L
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminAddSourceDialog(
    onDismiss: () -> Unit,
    onSubmit: (name: String, platform: EventSourcePlatform, channelOrPageId: String, feedOrPageUrl: String, keywordsFilter: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var platform by remember { mutableStateOf(EventSourcePlatform.YOUTUBE) }
    var channelOrPageId by remember { mutableStateOf("") }
    var feedOrPageUrl by remember { mutableStateOf("") }
    var keywordsFilter by remember { mutableStateOf("တရား,ဓမ္မ,live") }
    var menuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Event Source အသစ် ထည့်ရန်", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(expanded = menuOpen, onExpandedChange = { menuOpen = it }) {
                    OutlinedTextField(
                        value = platform.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Platform") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuOpen) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        EventSourcePlatform.entries.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.label) },
                                onClick = {
                                    platform = p
                                    menuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel / Page အမည် *") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_source_name_input")
                )
                OutlinedTextField(
                    value = channelOrPageId,
                    onValueChange = { channelOrPageId = it },
                    label = { Text("YouTube Channel ID (UC...) သို့မဟုတ် Page ID") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_source_id_input")
                )
                OutlinedTextField(
                    value = feedOrPageUrl,
                    onValueChange = { feedOrPageUrl = it },
                    label = { Text("HTTPS Feed / Page URL (YouTube UC.. ပါလျှင် အလွတ်ထားနိုင်)") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_source_url_input")
                )
                OutlinedTextField(
                    value = keywordsFilter,
                    onValueChange = { keywordsFilter = it },
                    label = { Text("Keywords Filter (comma-separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val validInput = name.isNotBlank() && (
                feedOrPageUrl.isNotBlank() ||
                    (platform == EventSourcePlatform.YOUTUBE && channelOrPageId.trim().startsWith("UC"))
                )
            DhammaRaisedButton(
                text = "ထည့်သွင်းမည်",
                enabled = validInput,
                onClick = { onSubmit(name, platform, channelOrPageId, feedOrPageUrl, keywordsFilter) },
                modifier = Modifier.testTag("admin_source_submit_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("မလုပ်တော့ပါ") }
        }
    )
}
