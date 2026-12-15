package com.dhammaaudiopro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.DhammaEvent
import com.dhammaaudiopro.data.model.EventFilterTab
import com.dhammaaudiopro.data.model.EventLifecycleStatus
import com.dhammaaudiopro.data.model.EventSourcePlatform
import com.dhammaaudiopro.data.remote.DhammaEventProcessor
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaAtmosphericBackdrop
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.DhammaSearchBar
import com.dhammaaudiopro.ui.components.PagodaAtmosphereBanner
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.theme.ClayMidnightSurface
import com.dhammaaudiopro.ui.theme.ClayOrangeAccent
import com.dhammaaudiopro.ui.theme.ClayPinkAccent
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DarkNavyPrimaryBottom
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.ui.theme.ForestGreenDeep
import com.dhammaaudiopro.ui.theme.PrimaryBaseShadow
import com.dhammaaudiopro.ui.theme.PrimaryCapHighlight
import com.dhammaaudiopro.ui.theme.SageMintAccent
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import com.dhammaaudiopro.ui.theme.WarmGoldSoft

@Composable
fun EventsScreen(
    events: List<DhammaEvent>,
    totalVerifiedCount: Int,
    query: String,
    activeFilter: EventFilterTab,
    isSyncing: Boolean,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (EventFilterTab) -> Unit,
    onRefresh: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onToggleReminder: (DhammaEvent) -> Unit,
    onShareEvent: (DhammaEvent) -> Unit
) {
    BackHandler { onClose() }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val liveCount = events.count { it.lifecycleStatus == EventLifecycleStatus.LIVE_NOW }

    DhammaAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        if (isDark) ClayMidnightSurface.copy(alpha = 0.88f)
                        else Color(0xFFFFFDF9).copy(alpha = 0.86f)
                    )
                    .border(
                        width = 0.8.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    )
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
                    modifier = Modifier.testTag("events_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.events_screen_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (liveCount > 0) {
                            "တိုက်ရိုက် LIVE $liveCount ခု · စုစုပေါင်း $totalVerifiedCount ခု"
                        } else {
                            "အတည်ပြုပြီး အစီအစဉ် $totalVerifiedCount ခု"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (liveCount > 0) ClayPinkAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            AnimatedActionIconTile(
                onClick = onRefresh,
                modifier = Modifier.testTag("events_refresh_button")
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "အစီအစဉ်သစ်များ စစ်ဆေးရန်",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "events_banner") {
                PagodaAtmosphereBanner(
                    photoRes = R.drawable.img_pagoda_sule,
                    photoDescription = "Sule Pagoda Myanmar Dhamma Live Events",
                    title = stringResource(R.string.events_screen_title),
                    subtitle = stringResource(R.string.events_screen_subtitle),
                    trailing = {
                        SacredIconBadge(
                            icon = Icons.Rounded.LiveTv,
                            tone = if (liveCount > 0) BadgeTone.SUNSET_GRADIENT else BadgeTone.TEAL,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                    }
                )
            }

            item(key = "events_search") {
                DhammaSearchBar(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = "တရားပွဲ၊ ဆရာတော် သို့မဟုတ် နေရာ ရှာဖွေရန်...",
                    testTag = "events_search_input"
                )
            }

            item(key = "events_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EventFilterTab.entries, key = { it.name }) { tab ->
                        val selected = tab == activeFilter
                        val chipShape = RoundedCornerShape(14.dp)
                        Surface(
                            shape = chipShape,
                            color = when {
                                selected && isDark -> DarkNavyPrimaryBottom
                                selected -> DeepTealPrimary
                                else -> MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected && isDark -> WarmGoldAccent.copy(alpha = 0.55f)
                                    selected -> Color.White.copy(alpha = 0.35f)
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            ),
                            shadowElevation = if (selected) 5.dp else 2.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(chipShape)
                                .clickable { onFilterChange(tab) }
                                .testTag("events_filter_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = when {
                                        selected && isDark -> WarmGoldSoft
                                        selected -> Color.White
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (events.isEmpty()) {
                item(key = "events_empty") {
                    DhammaEmbossedCard(shapeRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SacredIconBadge(
                                icon = Icons.Rounded.Event,
                                tone = BadgeTone.CREAM_MINT,
                                size = 54.dp,
                                iconSize = 26.dp
                            )
                            Text(
                                text = if (isSyncing) {
                                    "တရားပွဲအစီအစဉ်များ စစ်ဆေးနေပါသည်..."
                                } else if (query.isNotBlank()) {
                                    "\"$query\" နှင့် ကိုက်ညီသော တရားပွဲ မတွေ့ရှိပါ"
                                } else {
                                    "လက်ရှိတွင် အတည်ပြုပြီးသော တရားပွဲအစီအစဉ် မရှိသေးပါ"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "YouTube၊ Facebook နှင့် Website များမှ တရားပွဲသတင်းများကို စိစစ်အတည်ပြုပြီးပါက ဤနေရာတွင် အလိုအလျောက် ပေါ်လာပါမည်။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DhammaRaisedButton(
                                text = "ပြန်လည်စစ်ဆေးရန်",
                                icon = Icons.Rounded.Refresh,
                                onClick = onRefresh,
                                modifier = Modifier.testTag("events_empty_refresh_button")
                            )
                        }
                    }
                }
            } else {
                items(events, key = { it.id }) { event ->
                    DhammaEventCard(
                        event = event,
                        isDark = isDark,
                        onOpenUrl = onOpenUrl,
                        onToggleReminder = { onToggleReminder(event) },
                        onShareEvent = { onShareEvent(event) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun DhammaEventCard(
    event: DhammaEvent,
    isDark: Boolean,
    onOpenUrl: (String) -> Unit,
    onToggleReminder: () -> Unit,
    onShareEvent: () -> Unit
) {
    val context = LocalContext.current
    val watchUrl = event.liveUrl.ifBlank { event.sourceUrl }
    val isActionable = event.lifecycleStatus != EventLifecycleStatus.COMPLETED &&
        event.lifecycleStatus != EventLifecycleStatus.CANCELLED

    DhammaEmbossedCard(
        shapeRadius = 22.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (event.posterUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .background(ClayMidnightSurface)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(event.posterUrl)
                            .allowRgb565(true)
                            .build(),
                        contentDescription = event.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Status + Platform + Pinned Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (statusBg, statusText) = when (event.lifecycleStatus) {
                        EventLifecycleStatus.LIVE_NOW -> DangerCrimson to Color.White
                        EventLifecycleStatus.TODAY -> DeepTealPrimary to Color.White
                        EventLifecycleStatus.UPCOMING -> EmeraldAccent to Color.White
                        EventLifecycleStatus.POSTPONED -> ClayOrangeAccent to Color.White
                        EventLifecycleStatus.COMPLETED -> Color(0xFF475569) to Color.White
                        EventLifecycleStatus.CANCELLED -> Color(0xFF64748B) to Color.White
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = event.lifecycleStatus.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusText,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }

                    val platformBg = when (event.sourcePlatform) {
                        EventSourcePlatform.YOUTUBE -> Color(0xFFDC2626).copy(alpha = 0.14f)
                        EventSourcePlatform.FACEBOOK -> ForestGreenDeep.copy(alpha = 0.14f)
                        EventSourcePlatform.WEBSITE -> EmeraldAccent.copy(alpha = 0.14f)
                    }
                    val platformFg = when (event.sourcePlatform) {
                        EventSourcePlatform.YOUTUBE -> if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C)
                        EventSourcePlatform.FACEBOOK -> if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                        EventSourcePlatform.WEBSITE -> if (isDark) SageMintAccent else EmeraldAccent
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = platformBg
                    ) {
                        Text(
                            text = event.sourcePlatform.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = platformFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    if (event.pinned) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "အထူးသတ်မှတ်ထားသော ပွဲ",
                            tint = ClayOrangeAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Sayadaw + Time + Location metadata
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    EventMetaRow(
                        icon = Icons.Rounded.Person,
                        text = event.sayadawName,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    EventMetaRow(
                        icon = Icons.Rounded.Schedule,
                        text = DhammaEventProcessor.formatMyanmarDateTime(
                            startTimeEpochMs = event.startTimeEpochMs,
                            fallbackText = event.eventDateText,
                            timezoneId = event.timezoneId
                        ),
                        tint = if (isDark) SageMintAccent else DeepTealPrimary
                    )
                    if (event.location.isNotBlank()) {
                        EventMetaRow(
                            icon = Icons.Rounded.LocationOn,
                            text = event.location,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (event.organizer.isNotBlank() || event.sourcePageName.isNotBlank()) {
                        EventMetaRow(
                            icon = Icons.Rounded.CalendarMonth,
                            text = event.organizer.ifBlank { event.sourcePageName },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (event.description.isNotBlank()) {
                    Text(
                        text = event.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (watchUrl.isNotBlank()) {
                        DhammaRaisedButton(
                            text = if (event.lifecycleStatus == EventLifecycleStatus.LIVE_NOW) {
                                "တိုက်ရိုက်ကြည့်ရန်"
                            } else {
                                "အစီအစဉ်ဖွင့်ရန်"
                            },
                            icon = if (event.lifecycleStatus == EventLifecycleStatus.LIVE_NOW) {
                                Icons.Rounded.LiveTv
                            } else {
                                Icons.AutoMirrored.Rounded.OpenInNew
                            },
                            useWarmGradient = event.lifecycleStatus == EventLifecycleStatus.LIVE_NOW,
                            onClick = { onOpenUrl(watchUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("event_open_${event.id}")
                        )
                    }

                    if (isActionable) {
                        DhammaEmbossedSecondaryButton(
                            text = if (event.reminderEnabled) "သတိပေးမည်" else "သတိပေးရန်",
                            icon = if (event.reminderEnabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsNone
                            },
                            onClick = onToggleReminder,
                            modifier = Modifier
                                .then(if (watchUrl.isBlank()) Modifier.weight(1f) else Modifier)
                                .testTag("event_reminder_${event.id}")
                        )
                    }

                    AnimatedActionIconTile(
                        onClick = onShareEvent,
                        modifier = Modifier.testTag("event_share_${event.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "တရားပွဲ မျှဝေရန်",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EventMetaRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
