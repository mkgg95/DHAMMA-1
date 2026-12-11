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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.AdminEventDraft
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.model.AdminTab
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.DiscoveryLogEntry
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourceConfig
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
import com.dhammaaudiopro.ui.theme.ForestGreenDeep
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
    state: AdminUiState,
    onClose: () -> Unit,
    onLogin: (email: String, password: String, serverBaseUrl: String) -> Unit,
    onLogout: () -> Unit,
    onSelectTab: (AdminTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onDiscover: () -> Unit,
    onVerifyEvent: (eventId: String, status: EventVerificationStatus, note: String) -> Unit,
    onSaveEvent: (AdminEventDraft) -> Unit,
    onDeleteEvent: (eventId: String) -> Unit,
    onAddSource: (name: String, platform: EventSourcePlatform, channelOrPageId: String, feedOrPageUrl: String, keywordsFilter: String) -> Unit,
    onToggleSourceActive: (sourceId: String, active: Boolean) -> Unit,
    onDeleteSource: (sourceId: String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    BackHandler { onClose() }

    val session = state.session
    var editingDraft by remember { mutableStateOf<AdminEventDraft?>(null) }
    var deleteCandidate by remember { mutableStateOf<DhammaEvent?>(null) }
    var addSourceOpen by remember { mutableStateOf(false) }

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
                        text = "DHAMMA ADMIN PORTAL",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (session != null) {
                            "${session.email} (${session.role})"
                        } else {
                            "Server အတည်ပြု ဝင်ရောက်ရန်"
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
            AdminLoginGate(
                defaultServerUrl = state.serverBaseUrl,
                isLoading = state.isAuthLoading,
                errorMessage = state.authError,
                onLogin = onLogin
            )
        } else {
            AdminAuthenticatedBody(
                state = state,
                session = session,
                onSelectTab = onSelectTab,
                onSearchQueryChange = onSearchQueryChange,
                onDiscover = onDiscover,
                onCreateNewEvent = { editingDraft = AdminEventDraft(verificationStatus = EventVerificationStatus.VERIFIED) },
                onOpenAddSource = { addSourceOpen = true },
                onVerifyEvent = onVerifyEvent,
                onEditEvent = { evt ->
                    editingDraft = AdminEventDraft(
                        id = evt.id,
                        title = evt.title,
                        sayadawName = evt.sayadawName,
                        eventDateText = evt.eventDateText,
                        startTimeEpochMs = evt.startTimeEpochMs,
                        endTimeEpochMs = evt.endTimeEpochMs,
                        location = evt.location,
                        organizer = evt.organizer,
                        description = evt.description,
                        posterUrl = evt.posterUrl,
                        sourcePlatform = evt.sourcePlatform,
                        sourcePageName = evt.sourcePageName,
                        sourceUrl = evt.sourceUrl,
                        liveUrl = evt.liveUrl,
                        verificationStatus = evt.verificationStatus,
                        lifecycleStatus = evt.lifecycleStatus,
                        pinned = evt.pinned
                    )
                },
                onRequestDeleteEvent = { deleteCandidate = it },
                onToggleSourceActive = onToggleSourceActive,
                onDeleteSource = onDeleteSource,
                onOpenUrl = onOpenUrl
            )
        }
    }

    editingDraft?.let { initialDraft ->
        AdminEventEditorDialog(
            initial = initialDraft,
            onDismiss = { editingDraft = null },
            onSave = { updatedDraft ->
                editingDraft = null
                onSaveEvent(updatedDraft)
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
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("မလုပ်တော့ပါ")
                }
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
private fun AdminLoginGate(
    defaultServerUrl: String,
    isLoading: Boolean,
    errorMessage: String?,
    onLogin: (String, String, String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var serverUrl by remember(defaultServerUrl) { mutableStateOf(defaultServerUrl) }
    var showServerField by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DhammaEmbossedCard(shapeRadius = 22.dp) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.AdminPanelSettings,
                        tone = BadgeTone.TEAL,
                        size = 48.dp,
                        iconSize = 24.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Admin Account ဖြင့် ဝင်ရောက်ပါ",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Server-Side Bearer Token ဖြင့်သာ အတည်ပြုပေးပါသည်",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Admin Email") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_email_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = { showPassword = !showPassword }) {
                            Text(if (showPassword) "ဝှက်ရန်" else "ကြည့်ရန်")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input")
                )

                TextButton(onClick = { showServerField = !showServerField }) {
                    Text(
                        text = if (showServerField) "Backend URL ဝှက်ရန်" else "Backend Server URL ပြင်ဆင်ရန် (${serverUrl})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (showServerField) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("HTTPS Backend Base URL") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_server_url_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DangerCrimson.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_auth_error_box")
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                DhammaRaisedButton(
                    text = if (isLoading) "စစ်ဆေးနေပါသည်..." else "Admin ဝင်ရောက်မည်",
                    icon = Icons.Rounded.Lock,
                    enabled = !isLoading,
                    onClick = { onLogin(email, password, serverUrl) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_login_button")
                )
            }
        }
    }
}

@Composable
private fun AdminAuthenticatedBody(
    state: AdminUiState,
    session: AdminSession,
    onSelectTab: (AdminTab) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onDiscover: () -> Unit,
    onCreateNewEvent: () -> Unit,
    onOpenAddSource: () -> Unit,
    onVerifyEvent: (String, EventVerificationStatus, String) -> Unit,
    onEditEvent: (DhammaEvent) -> Unit,
    onRequestDeleteEvent: (DhammaEvent) -> Unit,
    onToggleSourceActive: (String, Boolean) -> Unit,
    onDeleteSource: (String) -> Unit,
    onOpenUrl: (String) -> Unit
) {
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
                    Text(
                        text = "Server: ${session.serverBaseUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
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
                            onClick = onCreateNewEvent,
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

        item(key = "admin_tabs") {
            val counts = mapOf(
                AdminTab.PENDING to state.pendingEvents.size,
                AdminTab.VERIFIED to state.verifiedEvents.size,
                AdminTab.REJECTED to state.rejectedEvents.size,
                AdminTab.HIDDEN to state.hiddenEvents.size,
                AdminTab.SOURCES to state.sources.size,
                AdminTab.LOGS to state.logs.size
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminTab.entries, key = { it.name }) { tab ->
                    val selected = tab == state.activeTab
                    val count = counts[tab] ?: 0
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
                                text = "${tab.label} ($count)",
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
            AdminTab.PENDING, AdminTab.VERIFIED, AdminTab.REJECTED, AdminTab.HIDDEN -> {
                item(key = "admin_event_search") {
                    DhammaSearchBar(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = "တရားပွဲအမည်၊ ဆရာတော် သို့မဟုတ် နေရာ စစ်ထုတ်ရန်...",
                        testTag = "admin_event_search_input"
                    )
                }

                val list = when (state.activeTab) {
                    AdminTab.PENDING -> state.pendingEvents
                    AdminTab.VERIFIED -> state.verifiedEvents
                    AdminTab.REJECTED -> state.rejectedEvents
                    AdminTab.HIDDEN -> state.hiddenEvents
                    else -> emptyList()
                }.let { raw ->
                    val q = BilingualSearchMap.expandSearchQuery(state.searchQuery)
                    if (q.normalized.isEmpty()) raw
                    else raw.filter { e ->
                        val hay = BilingualSearchMap.normalizeForSearch("${e.title} ${e.sayadawName} ${e.location} ${e.sourcePageName}")
                        BilingualSearchMap.matchesNormalized(q, hay, BilingualSearchMap.compactForSearch(hay))
                    }
                }

                if (list.isEmpty()) {
                    item(key = "admin_events_empty") {
                        AdminEmptyCard(
                            title = "${state.activeTab.label} တရားပွဲ မရှိသေးပါ",
                            subtitle = "အပေါ်ရှိ \"တရားပွဲသစ် ရှာဖွေရန်\" သို့မဟုတ် \"ပွဲအသစ်\" ဖြင့် စတင်နိုင်ပါသည်။"
                        )
                    }
                } else {
                    items(list, key = { it.id }) { event ->
                        AdminEventCard(
                            event = event,
                            isDark = isDark,
                            enabled = !state.isActionInProgress,
                            onApprove = { onVerifyEvent(event.id, EventVerificationStatus.VERIFIED, "Verified in Android Admin") },
                            onReject = { onVerifyEvent(event.id, EventVerificationStatus.REJECTED, "Rejected in Android Admin") },
                            onHide = { onVerifyEvent(event.id, EventVerificationStatus.HIDDEN, "Hidden in Android Admin") },
                            onEdit = { onEditEvent(event) },
                            onDelete = { onRequestDeleteEvent(event) },
                            onOpenUrl = onOpenUrl
                        )
                    }
                }
            }

            AdminTab.SOURCES -> {
                item(key = "admin_add_source_row") {
                    DhammaRaisedButton(
                        text = "YouTube / Facebook / Website ရင်းမြစ်အသစ် ထည့်ရန်",
                        icon = Icons.Rounded.RssFeed,
                        onClick = onOpenAddSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_add_source_button")
                    )
                }
                if (state.sources.isEmpty()) {
                    item(key = "admin_sources_empty") {
                        AdminEmptyCard(
                            title = "Event Source ရင်းမြစ်များ မရှိသေးပါ",
                            subtitle = "တရားဝင် YouTube Channel၊ Facebook Page သို့မဟုတ် Website Feed URL များကို ထည့်သွင်းပါ။"
                        )
                    }
                } else {
                    items(state.sources, key = { it.id }) { source ->
                        AdminSourceCard(
                            source = source,
                            enabled = !state.isActionInProgress,
                            onToggleActive = { active -> onToggleSourceActive(source.id, active) },
                            onDelete = { onDeleteSource(source.id) }
                        )
                    }
                }
            }

            AdminTab.LOGS -> {
                if (state.logs.isEmpty()) {
                    item(key = "admin_logs_empty") {
                        AdminEmptyCard(
                            title = "Discovery မှတ်တမ်း မရှိသေးပါ",
                            subtitle = "\"တရားပွဲသစ် ရှာဖွေရန်\" ခလုတ်ကို နှိပ်ပြီး ရင်းမြစ်များမှ စတင်ရှာဖွေကြည့်ပါ။"
                        )
                    }
                } else {
                    items(state.logs, key = { it.id }) { log ->
                        AdminDiscoveryLogCard(log = log)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminEmptyCard(title: String, subtitle: String) {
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
private fun AdminEventCard(
    event: DhammaEvent,
    isDark: Boolean,
    enabled: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onHide: () -> Unit,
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
                            text = event.lifecycleStatus.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (event.pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = ClayOrangeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row {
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
                text = "${event.sayadawName} · ${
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

@Composable
private fun AdminSourceCard(
    source: EventSourceConfig,
    enabled: Boolean,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    DhammaEmbossedCard(
        shapeRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_source_card_${source.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SacredIconBadge(
                icon = Icons.Rounded.RssFeed,
                tone = if (source.active) BadgeTone.EMERALD else BadgeTone.CREAM_MINT,
                size = 42.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${source.name} (${source.platform.label})",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (source.channelOrPageId.isNotBlank()) {
                    Text(
                        text = "ID: ${source.channelOrPageId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = source.feedOrPageUrl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Switch(
                checked = source.active,
                enabled = enabled,
                onCheckedChange = onToggleActive,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DeepTealPrimary
                ),
                modifier = Modifier.testTag("admin_source_toggle_${source.id}")
            )
            IconButton(
                onClick = onDelete,
                enabled = enabled,
                modifier = Modifier.testTag("admin_source_delete_${source.id}")
            ) {
                Icon(Icons.Rounded.Delete, contentDescription = "ရင်းမြစ် ဖျက်ရန်", tint = DangerCrimson)
            }
        }
    }
}

@Composable
private fun AdminDiscoveryLogCard(log: DiscoveryLogEntry) {
    val isErr = !log.status.equals("SUCCESS", ignoreCase = true)
    DhammaEmbossedCard(shapeRadius = 16.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SacredIconBadge(
                icon = Icons.Rounded.History,
                tone = if (isErr) BadgeTone.WARM_CRIMSON else BadgeTone.TEAL,
                size = 38.dp,
                iconSize = 18.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = log.sourceName.ifBlank { log.sourceId },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = "တွေ့ရှိ ${log.fetchedCount} · အသစ် ${log.insertedCount} · ထပ်နေ ${log.dedupedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (log.ranAt > 0L) {
                    Text(
                        text = DhammaEventProcessor.formatMyanmarDateTime(log.ranAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (log.errorMessage.isNotBlank()) {
                    Text(
                        text = log.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = DangerCrimson
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isErr) DangerCrimson.copy(alpha = 0.14f) else EmeraldAccent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = log.status,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isErr) DangerCrimson else ForestGreenDeep,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminEventEditorDialog(
    initial: AdminEventDraft,
    onDismiss: () -> Unit,
    onSave: (AdminEventDraft) -> Unit
) {
    var title by remember(initial) { mutableStateOf(initial.title) }
    var sayadawName by remember(initial) { mutableStateOf(initial.sayadawName) }
    var eventDateText by remember(initial) { mutableStateOf(initial.eventDateText) }
    var location by remember(initial) { mutableStateOf(initial.location) }
    var organizer by remember(initial) { mutableStateOf(initial.organizer) }
    var description by remember(initial) { mutableStateOf(initial.description) }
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
                        modifier = Modifier.menuAnchor().fillMaxWidth()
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
                    onSave(
                        initial.copy(
                            title = title.trim(),
                            sayadawName = sayadawName.trim(),
                            eventDateText = eventDateText.trim(),
                            location = location.trim(),
                            organizer = organizer.trim(),
                            description = description.trim(),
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
            TextButton(onClick = onDismiss) {
                Text("ပိတ်ရန်")
            }
        }
    )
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
                        modifier = Modifier.menuAnchor().fillMaxWidth()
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
                    label = { Text("Channel ID / Page ID") },
                    modifier = Modifier.fillMaxWidth().testTag("admin_source_id_input")
                )
                OutlinedTextField(
                    value = feedOrPageUrl,
                    onValueChange = { feedOrPageUrl = it },
                    label = { Text("HTTPS Feed / Page URL *") },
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
            DhammaRaisedButton(
                text = "ထည့်သွင်းမည်",
                enabled = name.isNotBlank() && feedOrPageUrl.isNotBlank(),
                onClick = { onSubmit(name, platform, channelOrPageId, feedOrPageUrl, keywordsFilter) },
                modifier = Modifier.testTag("admin_source_submit_button")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("မလုပ်တော့ပါ")
            }
        }
    )
}
