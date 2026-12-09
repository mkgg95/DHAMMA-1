package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.data.remote.CloudAccountState
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg

@Composable
fun SettingsScreen(
    settings: UserAppSettings,
    stats: LibraryStats,
    categoryCount: Int,
    downloadCount: Int,
    downloadedBytes: Long,
    searchHistoryCount: Int,
    cloudAccount: CloudAccountState,
    bottomPaddingDp: Int,
    onUpdateSettings: ((UserAppSettings) -> UserAppSettings) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onSignInGoogle: () -> Unit,
    onSyncCloudNow: () -> Unit,
    onSignOutAccount: () -> Unit,
    onShareApp: () -> Unit,
    onContactDeveloper: () -> Unit,
    onCopySupportEmail: (String) -> Unit,
    onOpenSupportEmail: (subject: String, body: String) -> Unit,
    onSubmitFeedback: suspend (
        senderName: String,
        senderEmail: String,
        category: String,
        subject: String,
        message: String
    ) -> Result<String>
) {
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }
    var supportOpen by remember { mutableStateOf(false) }
    var privacyOpen by remember { mutableStateOf(false) }
    var signOutConfirmOpen by remember { mutableStateOf(false) }

    LazyColumn(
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("ဆက်တင်", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "အကောင့် Cloud Sync၊ အသံဖွင့်စနစ်၊ Offline နှင့် Support Center",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 0. Optional Account & Cloud Sync
        item(key = "account_cloud_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "အကောင့်နှင့် Cloud Sync (ရွေးချယ်နိုင်သည်)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                GlassCard(
                    borderColor = if (cloudAccount.isSignedIn) EmeraldDone.copy(alpha = 0.38f)
                    else MaterialTheme.colorScheme.outline
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (cloudAccount.isSignedIn) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cloudAccount.photoUrl.startsWith("https://")) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(LocalContext.current)
                                                .data(cloudAccount.photoUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = cloudAccount.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = cloudAccount.displayName.ifBlank { "Dhamma Listener" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (cloudAccount.email.isNotBlank()) {
                                        Text(
                                            text = cloudAccount.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = EmeraldDoneBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CloudDone,
                                                contentDescription = null,
                                                tint = EmeraldDone,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (cloudAccount.isSyncing) "Sync လုပ်နေသည်..." else "Cloud Sync ချိတ်ဆက်ပြီး",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldDone
                                            )
                                        }
                                    }
                                }
                            }
                            if (!cloudAccount.syncStatusMessage.isNullOrBlank()) {
                                Text(
                                    text = cloudAccount.syncStatusMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSyncCloudNow,
                                    enabled = !cloudAccount.isSyncing && !cloudAccount.isAuthBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_cloud_sync_button")
                                ) {
                                    if (cloudAccount.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("ယခု Sync လုပ်ရန်", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { signOutConfirmOpen = true },
                                    enabled = !cloudAccount.isAuthBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("settings_sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ထွက်မည်", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SacredIconBadge(
                                    icon = Icons.Rounded.CloudSync,
                                    highlighted = true,
                                    size = 44.dp,
                                    iconSize = 22.dp
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Google ဖြင့် Cloud Sync ချိတ်ဆက်ရန်",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "အကောင့်မဝင်ဘဲ တရားနာယူနိုင်ပါသည်။ ဝင်ရောက်ပါက Favorites, Playlist နှင့် နားထောင်မှုမှတ်တမ်းများကို စက်အမျိုးမျိုးတွင် သိမ်းဆည်းပေးပါမည်။",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Button(
                                onClick = onSignInGoogle,
                                enabled = !cloudAccount.isAuthBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_google_sign_in_button")
                            ) {
                                if (cloudAccount.isAuthBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(17.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("ချိတ်ဆက်နေသည်...", style = MaterialTheme.typography.labelLarge)
                                } else {
                                    Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Google အကောင့်ဖြင့် ဝင်ရောက်ရန်", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1. Playback Settings
        item(key = "playback_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "အသံဖွင့်ခြင်းဆိုင်ရာ ဆက်တင်",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                GlassCard {
                    Column {
                        SettingRowContainer(
                            icon = Icons.Rounded.GraphicEq,
                            title = "အသံအရည်အသွေး",
                            subtitle = "အင်တာနက်မြန်နှုန်းနှင့် ကိုက်ညီသော အသံအရည်အသွေး"
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(modifier = Modifier.padding(3.dp)) {
                                    listOf("standard" to "ပုံမှန်", "high" to "အမြင့်").forEach { (key, label) ->
                                        val selected = settings.audioQuality == key
                                        Surface(
                                            onClick = { onUpdateSettings { it.copy(audioQuality = key) } },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.Speed,
                            title = "မူလအသံဖွင့်နှုန်း",
                            subtitle = "တရားတော်အသစ် စဖွင့်ချိန် အသုံးပြုမည့် အမြန်နှုန်း"
                        ) {
                            Box {
                                OutlinedButton(
                                    onClick = { speedMenuExpanded = true },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("settings_speed_button")
                                ) {
                                    Text("${settings.defaultSpeed}x", style = MaterialTheme.typography.labelLarge)
                                }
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
                            icon = Icons.Rounded.DarkMode,
                            title = "ညဘက်မြင်ကွင်း (Dark Mode)",
                            subtitle = "ညဘက် တရားနာယူချိန် မျက်စိအေးစေရန်"
                        ) {
                            Switch(
                                checked = settings.darkTheme,
                                onCheckedChange = { checked -> onUpdateSettings { it.copy(darkTheme = checked) } },
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("settings_dark_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.Notifications,
                            title = "အသံဖွင့် အသိပေးချက်",
                            subtitle = "Notification Bar နှင့် Lock Screen ထိန်းချုပ်မှုများ"
                        ) {
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = onToggleNotifications,
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("settings_notification_switch")
                            )
                        }
                    }
                }
            }
        }

        // 2. Offline & History Preferences (clean, zero admin tools, zero internal paths)
        item(key = "offline_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Offline နှင့် မှတ်တမ်း စီမံမှု",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                GlassCard {
                    Column {
                        SettingRowContainer(
                            icon = Icons.Rounded.Wifi,
                            title = "Wi-Fi ဖြင့်သာ Download လုပ်ရန်",
                            subtitle = "မိုဘိုင်းဒေတာ မကုန်စေရန် Wi-Fi ချိတ်မှသာ သိမ်းဆည်းမည်"
                        ) {
                            Switch(
                                checked = settings.wifiOnlyDownload,
                                onCheckedChange = { checked -> onUpdateSettings { it.copy(wifiOnlyDownload = checked) } },
                                colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("settings_wifi_switch")
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.DownloadDone,
                            title = "Offline သိမ်းဆည်းထားသော တရားတော်",
                            subtitle = "အင်တာနက်မလို နာယူနိုင်သည့် တရားတော် ${formatNumber(downloadCount)} ပုဒ် (${formatBytes(downloadedBytes)})"
                        ) {}

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "ယာယီမှတ်တမ်း ရှင်းလင်းရန်",
                            subtitle = "ရှာဖွေမှုမှတ်တမ်း ${formatNumber(searchHistoryCount)} ခုကို ရှင်းလင်းမည် (Offline ဖိုင်များ မပျက်ပါ)"
                        ) {
                            OutlinedButton(
                                onClick = onClearCache,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("settings_clear_cache_button")
                            ) {
                                Text("ရှင်းလင်း", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 3. Support, Privacy & About
        item(key = "about_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "အကူအညီ၊ ကိုယ်ရေးလုံခြုံမှုနှင့် App အချက်အလက်",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                GlassCard {
                    Column {
                        ClickableSettingRow(
                            icon = Icons.Rounded.SupportAgent,
                            title = "အကူအညီနှင့် ဆက်သွယ်ရန် (Support Center)",
                            subtitle = "${DhammaCatalogConstants.SUPPORT_EMAIL} · အကြံပြုချက်နှင့် Bug Report",
                            highlighted = true,
                            onClick = { supportOpen = true },
                            modifier = Modifier.testTag("settings_support_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.PrivacyTip,
                            title = "ကိုယ်ရေးလုံခြုံမှုနှင့် စည်းကမ်းချက်များ",
                            subtitle = "Privacy Policy, Terms of Use နှင့် ဒေတာအသုံးပြုမှု",
                            onClick = { privacyOpen = true },
                            modifier = Modifier.testTag("settings_privacy_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.Info,
                            title = "App အကြောင်း (Version ${DhammaCatalogConstants.APP_VERSION_NAME})",
                            subtitle = "ရည်ရွယ်ချက်၊ လုပ်ဆောင်ချက်များနှင့် စုစည်းမှုအခြေအနေ",
                            onClick = { aboutOpen = true },
                            modifier = Modifier.testTag("settings_about_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Rounded.Share,
                            title = "DHAMMA AUDIO ကို မျှဝေရန်",
                            subtitle = "မိတ်ဆွေ၊ မိသားစုများထံ တရားတော် App ကို ဓမ္မဒါန မျှဝေပါ",
                            onClick = onShareApp,
                            modifier = Modifier.testTag("settings_share_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            title = "Developer Page (Facebook)",
                            subtitle = "သတင်းအသစ်များနှင့် တရားတော်တောင်းဆိုမှုများ",
                            trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                            onClick = onContactDeveloper,
                            modifier = Modifier.testTag("settings_contact_row")
                        )
                    }
                }
            }
        }
    }

    if (signOutConfirmOpen) {
        AlertDialog(
            onDismissRequest = { signOutConfirmOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("အကောင့်မှ ထွက်ခွာမည်လား?") },
            text = {
                Text(
                    text = "Google အကောင့်မှ ထွက်ခွာသော်လည်း စက်ထဲတွင် Offline Download လုပ်ထားသော တရားတော်များ ဆက်လက်ရှိနေပါမည်။",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        signOutConfirmOpen = false
                        onSignOutAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("ထွက်ခွာမည်")
                }
            },
            dismissButton = {
                TextButton(onClick = { signOutConfirmOpen = false }) {
                    Text("မလုပ်တော့ပါ")
                }
            }
        )
    }

    if (supportOpen) {
        SupportContactDialog(
            cloudAccount = cloudAccount,
            onDismiss = { supportOpen = false },
            onCopyEmail = onCopySupportEmail,
            onOpenEmailIntent = onOpenSupportEmail,
            onSignInGoogle = {
                supportOpen = false
                onSignInGoogle()
            },
            onSubmitFeedback = onSubmitFeedback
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
                    Image(
                        painter = painterResource(R.drawable.dhamma_brand_icon),
                        contentDescription = "DHAMMA AUDIO",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text("DHAMMA AUDIO", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "v${DhammaCatalogConstants.APP_VERSION_NAME} · မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "DHAMMA AUDIO သည် ပြည်တွင်းပြည်ပရှိ ဗုဒ္ဓဘာသာဝင်များအနေဖြင့် မြန်မာဆရာတော်ကြီးများ ဟောကြားတော်မူခဲ့သော တရားတော်များ၊ ပရိတ်ကြီး (၁၁) သုတ်၊ ပဋ္ဌာန်းတရားတော်များနှင့် ဝိပဿနာ ရှုမှတ်နည်းများကို အေးချမ်းတည်ငြိမ်စွာ နာယူနိုင်ရန် ဓမ္မဒါနအဖြစ် တည်ဆောက်ထားသော Android Application ဖြစ်ပါသည်။",
                        style = MaterialTheme.typography.bodySmall
                    )
                    GlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("တရားတော် စုစည်းမှု အခြေအနေ", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "တရားတော်ပေါင်း ${formatNumber(stats.totalAudios)} ပုဒ် · ဆရာတော် ${formatNumber(stats.totalSayadaws)} ပါး · ကဏ္ဍ ${formatNumber(categoryCount)} ခု",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Offline သိမ်းဆည်းပြီး: ${formatNumber(downloadCount)} ပုဒ်",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    GlassCard(shape = RoundedCornerShape(14.dp)) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("ကိုယ်ရေးလုံခြုံမှုနှင့် ဆက်သွယ်ရန်", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "အကောင့်မဝင်ဘဲ တရားနာယူနိုင်ပါသည်။ Google Cloud Sync ကို ရွေးချယ်အသုံးပြုနိုင်ပြီး Support Email (${DhammaCatalogConstants.SUPPORT_EMAIL}) သို့ အချိန်မရွေး ဆက်သွယ်နိုင်ပါသည်။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "• နောက်ခံအသံဖွင့်စနစ် (Screen ပိတ်ထားချိန်နှင့် Lock Screen မှ ထိန်းချုပ်နိုင်ခြင်း)\n• အင်တာနက်မလို Offline နားထောင်ရန် Download သိမ်းဆည်းနိုင်ခြင်း\n• Google Sign-In ဖြင့် Favorites နှင့် Playlists Cloud Sync လုပ်နိုင်ခြင်း\n• အိပ်ချိန်သတ်မှတ်စက် (Sleep Timer)၊ အမြန်နှုန်း (0.5x–2x)၊ Shuffle နှင့် Repeat\n• မြန်မာ (Unicode) နှင့် အင်္ဂလိပ် နှစ်ဘာသာဖြင့် တရားတော်နှင့် ဆရာတော် ရှာဖွေနိုင်ခြင်း",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        aboutOpen = false
                        supportOpen = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Support ကို ဆက်သွယ်ရန်")
                }
            },
            dismissButton = {
                TextButton(onClick = { aboutOpen = false }) { Text("ပိတ်ရန်") }
            }
        )
    }
}

@Composable
private fun SettingRowContainer(
    icon: ImageVector,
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
        SacredIconBadge(icon = icon, size = 40.dp, iconSize = 20.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing()
    }
}

@Composable
private fun ClickableSettingRow(
    icon: ImageVector,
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
            .background(
                if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SacredIconBadge(
            icon = icon,
            highlighted = highlighted,
            size = 40.dp,
            iconSize = 20.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            imageVector = trailingIcon,
            contentDescription = null,
            tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
    }
}
