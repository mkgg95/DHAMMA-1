package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WifiLock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dhammaaudio.kmpzqx.R
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.StorageUsageSummary
import com.dhammaaudiopro.data.model.SyncStatusUiState
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaMiniOrbArrow
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.SacredPainterBadge
import com.dhammaaudiopro.ui.components.dhammaSmoothScrollCard
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.SageMintAccent

@Composable
fun SettingsScreen(
    settings: UserAppSettings,
    stats: LibraryStats,
    categoryCount: Int,
    downloadCount: Int,
    downloadedBytes: Long,
    searchHistoryCount: Int,
    bottomPaddingDp: Int,
    onUpdateSettings: ((UserAppSettings) -> UserAppSettings) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onShareApp: () -> Unit,
    onContactDeveloper: () -> Unit,
    onCopySupportEmail: (String) -> Unit,
    onOpenSupportEmail: (subject: String, body: String) -> Unit,
    onManageOfflineStorage: () -> Unit = {},
    accountUser: AccountUser = AccountUser(),
    syncStatus: SyncStatusUiState = SyncStatusUiState(),
    storageUsage: StorageUsageSummary = StorageUsageSummary(),
    onOpenAccount: () -> Unit = {},
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState()
) {
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var supportOpen by remember { mutableStateOf(false) }
    var privacyOpen by remember { mutableStateOf(false) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = (bottomPaddingDp + 24).dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            DhammaEmbossedCard(
                shapeRadius = 20.dp,
                modifier = Modifier.dhammaSmoothScrollCard(listState, "header")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SacredIconBadge(
                        icon = Icons.Rounded.Spa,
                        tone = BadgeTone.TEAL,
                        size = 48.dp,
                        iconSize = 25.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("ဆက်တင်", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "အသံဖွင့်စနစ်၊ Cloud Sync၊ Offline သိမ်းဆည်းမှုနှင့် Support Center",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 0. Google Account & Cloud Sync Hub
        item(key = "account_section") {
            Column(
                modifier = Modifier.dhammaSmoothScrollCard(listState, "account_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Google Account နှင့် Cloud Backup",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DhammaEmbossedCard(shapeRadius = 18.dp) {
                    val accTitle = if (accountUser.isSignedIn) {
                        accountUser.displayName.ifBlank { accountUser.email.ifBlank { "Google Account" } }
                    } else {
                        "Google Account ဖြင့် ဝင်ရောက်ရန်"
                    }
                    val accSubtitle = if (accountUser.isSignedIn) {
                        "${accountUser.email} · ${syncStatus.state.label}"
                    } else {
                        "Guest Mode · Cloud Backup, Sync & Restore အသုံးပြုရန် ဝင်ရောက်ပါ"
                    }
                    ClickableSettingRow(
                        icon = if (accountUser.isSignedIn) Icons.Rounded.CloudDone else Icons.Rounded.AccountCircle,
                        badgeTone = if (accountUser.isSignedIn) BadgeTone.EMERALD else BadgeTone.TEAL,
                        title = accTitle,
                        subtitle = accSubtitle,
                        highlighted = accountUser.isSignedIn,
                        onClick = onOpenAccount,
                        modifier = Modifier.testTag("settings_account_row")
                    )
                }
            }
        }

        // 1. Playback Settings
        item(key = "playback_section") {
            Column(
                modifier = Modifier.dhammaSmoothScrollCard(listState, "playback_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "အသံဖွင့်ခြင်းဆိုင်ရာ ဆက်တင်",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DhammaEmbossedCard(shapeRadius = 18.dp) {
                    Column {
                        SettingRowContainer(
                            icon = Icons.Rounded.Tune,
                            badgeTone = BadgeTone.TEAL,
                            title = "အသံအရည်အသွေး",
                            subtitle = "အင်တာနက်မြန်နှုန်းနှင့် ကိုက်ညီသော အသံအရည်အသွေး"
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(11.dp))
                                    .padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                listOf("standard" to "ပုံမှန်", "high" to "အမြင့်").forEach { (key, label) ->
                                    val selected = settings.audioQuality == key
                                    val pillLip = if (selected) Color(0xFF218499) else Color.Transparent
                                    val pillCap = if (selected) {
                                        listOf(Color(0xFFC3F7F4), Color(0xFF3AC0CE))
                                    } else {
                                        listOf(Color.Transparent, Color.Transparent)
                                    }
                                    val pillText = if (selected) InkCharcoal else MaterialTheme.colorScheme.onSurface
                                    Box(
                                        modifier = Modifier
                                            .shadow(elevation = if (selected) 4.dp else 0.dp, shape = RoundedCornerShape(9.dp), clip = false)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(pillLip)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = if (selected) 2.5.dp else 0.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Brush.verticalGradient(pillCap))
                                                .clickable { onUpdateSettings { it.copy(audioQuality = key) } }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = pillText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.AvTimer,
                            badgeTone = BadgeTone.EMERALD,
                            title = "မူလအသံဖွင့်နှုန်း",
                            subtitle = "တရားတော်အသစ် စဖွင့်ချိန် အသုံးပြုမည့် အမြန်နှုန်း"
                        ) {
                            Box {
                                DhammaEmbossedSecondaryButton(
                                    onClick = { speedMenuExpanded = true },
                                    text = "${settings.defaultSpeed}x",
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("settings_speed_button")
                                )
                                DropdownMenu(
                                    expanded = speedMenuExpanded,
                                    onDismissRequest = { speedMenuExpanded = false }
                                ) {
                                    DhammaCatalogConstants.PLAYBACK_SPEEDS.forEach { spd ->
                                        DropdownMenuItem(
                                            text = { Text("${spd}x") },
                                            onClick = {
                                                speedMenuExpanded = false
                                                onUpdateSettings { it.copy(defaultSpeed = spd) }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.NotificationsActive,
                            badgeTone = BadgeTone.SUNSET_GRADIENT,
                            title = "အသံဖွင့် အသိပေးချက်",
                            subtitle = "Notification Bar နှင့် Lock Screen ထိန်းချုပ်မှုများ"
                        ) {
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = onToggleNotifications,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DeepTealPrimary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("settings_notification_switch")
                            )
                        }
                    }
                }
            }
        }

        // 2. Offline & History Preferences
        item(key = "offline_section") {
            Column(
                modifier = Modifier.dhammaSmoothScrollCard(listState, "offline_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "အော့ဖ်လိုင်း နှင့် မှတ်တမ်း စီမံမှု",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DhammaEmbossedCard(shapeRadius = 18.dp) {
                    Column {
                        SettingRowContainer(
                            icon = Icons.Rounded.DownloadForOffline,
                            badgeTone = BadgeTone.EMERALD,
                            title = "နားထောင်ပြီးသော တရား အလိုအလျောက် သိမ်းရန်",
                            subtitle = "အသံတရားဖွင့်လိုက်တိုင်း အော့ဖ်လိုင်း အသင့်ဖြစ်စေရန် အလိုအလျောက် သိမ်းဆည်းမည်"
                        ) {
                            Switch(
                                checked = settings.autoOfflineSave,
                                onCheckedChange = { checked -> onUpdateSettings { it.copy(autoOfflineSave = checked) } },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DeepTealPrimary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("settings_auto_offline_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.WifiLock,
                            badgeTone = BadgeTone.TEAL,
                            title = "Wi-Fi ဖြင့်သာ Download လုပ်ရန်",
                            subtitle = "မိုဘိုင်းဒေတာ မကုန်စေရန် Wi-Fi ချိတ်မှသာ သိမ်းဆည်းမည်"
                        ) {
                            Switch(
                                checked = settings.wifiOnlyDownload,
                                onCheckedChange = { checked ->
                                    onUpdateSettings {
                                        it.copy(
                                            wifiOnlyDownload = checked,
                                            allowMobileDataDownload = if (checked) false else it.allowMobileDataDownload
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DeepTealPrimary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("settings_wifi_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.SignalCellularAlt,
                            badgeTone = BadgeTone.TEAL,
                            title = "Mobile Data ဖြင့် Download ခွင့်ပြုရန်",
                            subtitle = "Wi-Fi မရှိချိန် မိုဘိုင်းအင်တာနက်ဖြင့် Download ဆွဲခွင့်ပြုမည်"
                        ) {
                            Switch(
                                checked = settings.allowMobileDataDownload && !settings.wifiOnlyDownload,
                                onCheckedChange = { checked ->
                                    onUpdateSettings {
                                        it.copy(
                                            allowMobileDataDownload = checked,
                                            wifiOnlyDownload = if (checked) false else it.wifiOnlyDownload
                                        )
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = DeepTealPrimary,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    uncheckedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("settings_mobile_data_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        val storageSubtitle = buildString {
                            append("အော့ဖ်လိုင်း ${formatNumber(downloadCount)} ဖိုင် (${formatBytes(downloadedBytes)})")
                            if (storageUsage.offlineTotalBytes > 0L) {
                                append(" · အသံ ${formatBytes(storageUsage.audioBytes)}, ဗီဒီယို ${formatBytes(storageUsage.videoBytes)}, တရားစာပေ ${formatBytes(storageUsage.pdfBytes)}")
                            }
                            if (storageUsage.availableDeviceBytes > 0L) {
                                append(" · ကျန်နေရာ ${formatBytes(storageUsage.availableDeviceBytes)}")
                            }
                        }

                        ClickableSettingRow(
                            icon = Icons.Rounded.OfflinePin,
                            badgeTone = BadgeTone.EMERALD,
                            title = "အော့ဖ်လိုင်း သိမ်းဆည်းမှုနှင့် စက်နေရာ",
                            subtitle = storageSubtitle,
                            onClick = onManageOfflineStorage,
                            modifier = Modifier.testTag("settings_manage_offline_row")
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.CleaningServices,
                            badgeTone = BadgeTone.WARM_CRIMSON,
                            title = "Cache နှင့် ယာယီမှတ်တမ်း ရှင်းလင်းရန်",
                            subtitle = "Cache ${formatBytes(storageUsage.cacheBytes)} နှင့် ရှာဖွေမှု ${formatNumber(searchHistoryCount)} ခုကို ရှင်းမည် (အော့ဖ်လိုင်း ဖိုင်များ မပျက်ပါ)"
                        ) {
                            DhammaEmbossedSecondaryButton(
                                onClick = onClearCache,
                                text = "ရှင်းလင်း",
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("settings_clear_cache_button")
                            )
                        }
                    }
                }
            }
        }

        // 3. Support, Privacy & About
        item(key = "about_section") {
            Column(
                modifier = Modifier.dhammaSmoothScrollCard(listState, "about_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "အကူအညီ၊ ကိုယ်ရေးလုံခြုံမှုနှင့် App အချက်အလက်",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                DhammaEmbossedCard(shapeRadius = 18.dp) {
                    Column {
                        ClickableSettingRow(
                            icon = Icons.Rounded.HeadsetMic,
                            badgeTone = BadgeTone.TEAL,
                            title = "အကူအညီနှင့် ဆက်သွယ်ရန် (Support Center)",
                            subtitle = "${DhammaCatalogConstants.SUPPORT_EMAIL} · အကြံပြုချက်နှင့် Bug Report",
                            highlighted = true,
                            onClick = { supportOpen = true },
                            modifier = Modifier.testTag("settings_support_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.VerifiedUser,
                            badgeTone = BadgeTone.CREAM_MINT,
                            title = "ကိုယ်ရေးလုံခြုံမှုနှင့် စည်းကမ်းချက်များ",
                            subtitle = "Privacy Policy, Terms of Use နှင့် ဒေတာအသုံးပြုမှု",
                            onClick = { privacyOpen = true },
                            modifier = Modifier.testTag("settings_privacy_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.Spa,
                            badgeTone = BadgeTone.EMERALD,
                            title = "App အကြောင်း (Version ${DhammaCatalogConstants.APP_VERSION_NAME})",
                            subtitle = "ရည်ရွယ်ချက်၊ လုပ်ဆောင်ချက်များနှင့် စုစည်းမှုအခြေအနေ",
                            onClick = { aboutOpen = true },
                            modifier = Modifier.testTag("settings_about_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.CardGiftcard,
                            badgeTone = BadgeTone.SUNSET_GRADIENT,
                            title = "DHAMMA AUDIO ကို မျှဝေရန်",
                            subtitle = "မိတ်ဆွေ၊ မိသားစုများထံ တရားတော် App ကို ဓမ္မဒါန မျှဝေပါ",
                            onClick = onShareApp,
                            modifier = Modifier.testTag("settings_share_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            iconPainter = painterResource(R.drawable.ic_facebook),
                            badgeTone = BadgeTone.FACEBOOK,
                            title = "Facebook Account မှတစ်ဆင့် ဆက်သွယ်ရန်",
                            subtitle = "App အတွက် အကြံပြုချက်များနှင့် တရားတော်တောင်းဆိုစာများ ပေးပို့နိုင်ပါသည်",
                            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = onContactDeveloper,
                            modifier = Modifier.testTag("settings_contact_row")
                        )
                    }
                }
            }
        }
    }

    if (supportOpen) {
        SupportContactDialog(
            onDismiss = { supportOpen = false },
            onCopyEmail = onCopySupportEmail,
            onOpenEmailIntent = onOpenSupportEmail
        )
    }

    if (privacyOpen) {
        PrivacyAndTermsDialog(
            onDismiss = { privacyOpen = false },
            onOpenSupport = { supportOpen = true }
        )
    }

    if (aboutOpen) {
        AlertDialog(
            onDismissRequest = { aboutOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(14.dp), clip = false)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, SageMintAccent.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    ) {
                        Image(
                            painter = painterResource(R.drawable.dhamma_launcher_logo),
                            contentDescription = "DHAMMA AUDIO",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DHAMMA AUDIO", style = MaterialTheme.typography.titleLarge)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "v${DhammaCatalogConstants.APP_VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "ဓမ္မဒါန အသံစုစည်းမှု",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DhammaEmbossedCard(shapeRadius = 15.dp) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ရည်ရွယ်ချက်",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "ပြည်တွင်းပြည်ပရှိ ဗုဒ္ဓဘာသာဝင်များအနေဖြင့် မြန်မာဆရာတော်ကြီးများ ဟောကြားတော်မူခဲ့သော တရားတော်များ၊ ပရိတ်ကြီး (၁၁) သုတ်၊ ပဋ္ဌာန်းတရားတော်များနှင့် ဝိပဿနာ ရှုမှတ်နည်းများကို အေးချမ်းတည်ငြိမ်စွာ နာယူနိုင်ရန် ဓမ္မဒါနအဖြစ် တည်ဆောက်ထားသော Android Application ဖြစ်ပါသည်။",
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DhammaEmbossedCard(shapeRadius = 15.dp) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("တရားတော် စုစည်းမှု အခြေအနေ", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutStatPill(
                                    icon = Icons.Rounded.GraphicEq,
                                    tone = BadgeTone.TEAL,
                                    value = "${formatNumber(stats.totalAudios)} ပုဒ်",
                                    label = "တရားတော်ပေါင်း",
                                    modifier = Modifier.weight(1f)
                                )
                                AboutStatPill(
                                    icon = Icons.Rounded.RecordVoiceOver,
                                    tone = BadgeTone.EMERALD,
                                    value = "${formatNumber(stats.totalSayadaws)} ပါး",
                                    label = "ဆရာတော်များ",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AboutStatPill(
                                    icon = Icons.Rounded.Category,
                                    tone = BadgeTone.CREAM_MINT,
                                    value = "${formatNumber(categoryCount)} ခု",
                                    label = "ကဏ္ဍအမျိုးအစား",
                                    modifier = Modifier.weight(1f)
                                )
                                AboutStatPill(
                                    icon = Icons.Rounded.OfflinePin,
                                    tone = BadgeTone.MIDNIGHT_TEAL,
                                    value = "${formatNumber(downloadCount)} ပုဒ်",
                                    label = "ဒေါင်းလုဒ်ဖိုင်များ",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    DhammaEmbossedCard(shapeRadius = 15.dp) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("အဓိက လုပ်ဆောင်ချက်များ", style = MaterialTheme.typography.titleSmall)
                            AboutFeatureRow(
                                icon = Icons.Rounded.Headphones,
                                tone = BadgeTone.TEAL,
                                title = "နောက်ခံအသံဖွင့်စနစ် (Media3)",
                                description = "Screen ပိတ်ထားချိန်နှင့် Lock Screen မှ ထိန်းချုပ်နာယူနိုင်ခြင်း"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AboutFeatureRow(
                                icon = Icons.Rounded.OfflinePin,
                                tone = BadgeTone.EMERALD,
                                title = "အော့ဖ်လိုင်း နာယူမှု",
                                description = "အင်တာနက်မလို နားထောင်ရန် Download သိမ်းဆည်းနိုင်ခြင်း"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AboutFeatureRow(
                                icon = Icons.Rounded.Favorite,
                                tone = BadgeTone.CREAM_MINT,
                                title = "Favorites နှင့် Playlists",
                                description = "နှစ်သက်ရာ တရားတော်များကို စက်ထဲတွင် စီမံသိမ်းဆည်းနိုင်ခြင်း"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AboutFeatureRow(
                                icon = Icons.Rounded.Bedtime,
                                tone = BadgeTone.MIDNIGHT_TEAL,
                                title = "Sleep Timer နှင့် အမြန်နှုန်း",
                                description = "အိပ်ချိန်သတ်မှတ်စက်၊ 0.5x–2x အမြန်နှုန်း၊ Shuffle နှင့် Repeat"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            AboutFeatureRow(
                                icon = Icons.Rounded.Search,
                                tone = BadgeTone.TEAL,
                                title = "နှစ်ဘာသာ ရှာဖွေမှုစနစ်",
                                description = "မြန်မာ (Unicode) နှင့် အင်္ဂလိပ် နှစ်ဘာသာဖြင့် ရှာဖွေနိုင်ခြင်း"
                            )
                        }
                    }

                    DhammaEmbossedCard(shapeRadius = 15.dp) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SacredIconBadge(
                                icon = Icons.Rounded.Shield,
                                tone = BadgeTone.CREAM_MINT,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("ကိုယ်ရေးလုံခြုံမှုနှင့် ဆက်သွယ်ရန်", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "အကောင့်ဝင်ရန် မလိုဘဲ လွတ်လပ်စွာ တရားနာယူနိုင်ပါသည်။ Favorites နှင့် Playlists များကို စက်ထဲ၌သာ သီးသန့်သိမ်းဆည်းပေးပြီး Support (${DhammaCatalogConstants.SUPPORT_EMAIL}) သို့ အချိန်မရွေး ဆက်သွယ်နိုင်ပါသည်။",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "Support ကို ဆက်သွယ်ရန်",
                    icon = Icons.Rounded.HeadsetMic,
                    onClick = {
                        aboutOpen = false
                        supportOpen = true
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                )
            },
            dismissButton = {
                TextButton(onClick = { aboutOpen = false }) {
                    Text("ပိတ်ရန်", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun AboutStatPill(
    icon: ImageVector,
    tone: BadgeTone,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SacredIconBadge(
            icon = icon,
            tone = tone,
            size = 32.dp,
            iconSize = 16.dp
        )
        Column {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AboutFeatureRow(
    icon: ImageVector,
    tone: BadgeTone,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SacredIconBadge(
            icon = icon,
            tone = tone,
            size = 34.dp,
            iconSize = 17.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingRowContainer(
    icon: ImageVector,
    badgeTone: BadgeTone,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SacredIconBadge(
            icon = icon,
            tone = badgeTone,
            size = 44.dp,
            iconSize = 21.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
private fun ClickableSettingRow(
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    badgeTone: BadgeTone,
    title: String,
    subtitle: String,
    trailingIcon: ImageVector = Icons.Rounded.ChevronRight,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (highlighted) {
                    Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (iconPainter != null) {
            SacredPainterBadge(
                painter = iconPainter,
                tone = badgeTone,
                size = 44.dp,
                iconSize = 22.dp
            )
        } else if (icon != null) {
            SacredIconBadge(
                icon = icon,
                tone = badgeTone,
                size = 44.dp,
                iconSize = 21.dp
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DhammaMiniOrbArrow(
            icon = trailingIcon,
            highlighted = highlighted,
            size = 32.dp,
            iconSize = 17.dp
        )
    }
}
