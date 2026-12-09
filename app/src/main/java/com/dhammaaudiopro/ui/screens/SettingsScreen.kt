package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.R
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.model.LibraryStats
import com.dhammaaudiopro.data.model.UserAppSettings
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber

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
    onRequestExit: () -> Unit
) {
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var aboutOpen by remember { mutableStateOf(false) }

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
                    text = "အသံဖွင့်စနစ်၊ Offline နားထောင်မှုနှင့် App အချက်အလက်",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                            icon = Icons.Filled.GraphicEq,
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
                            icon = Icons.Filled.Speed,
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
                            icon = Icons.Filled.DarkMode,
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
                            icon = Icons.Filled.Notifications,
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
                            icon = Icons.Filled.Wifi,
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
                            icon = Icons.Filled.DownloadDone,
                            title = "Offline သိမ်းဆည်းထားသော တရားတော်",
                            subtitle = "အင်တာနက်မလို နာယူနိုင်သည့် တရားတော် ${formatNumber(downloadCount)} ပုဒ် (${formatBytes(downloadedBytes)})"
                        ) {}

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SettingRowContainer(
                            icon = Icons.Filled.DeleteSweep,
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

        // 3. About & Contact
        item(key = "about_section") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "App အချက်အလက်နှင့် ဆက်သွယ်ရန်",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                GlassCard {
                    Column {
                        ClickableSettingRow(
                            icon = Icons.Filled.Info,
                            title = "App အကြောင်း (အသေးစိတ်)",
                            subtitle = "ရည်ရွယ်ချက်၊ လုပ်ဆောင်ချက်များ၊ ကိုယ်ရေးလုံခြုံမှုနှင့် Version 1.0.0",
                            onClick = { aboutOpen = true },
                            modifier = Modifier.testTag("settings_about_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.Filled.Share,
                            title = "DHAMMA AUDIO ကို မျှဝေရန်",
                            subtitle = "မိတ်ဆွေ၊ မိသားစုများထံ တရားတော် App ကို ဓမ္မဒါန မျှဝေပါ",
                            onClick = onShareApp,
                            modifier = Modifier.testTag("settings_share_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.AutoMirrored.Filled.Message,
                            title = "Developer ကို ဆက်သွယ်ရန်",
                            subtitle = "အကြံပြုချက်နှင့် တရားတော်တောင်းဆိုမှုများ ပေးပို့ရန်",
                            trailingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                            highlighted = true,
                            onClick = onContactDeveloper,
                            modifier = Modifier.testTag("settings_contact_row")
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        ClickableSettingRow(
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            title = "App မှ ထွက်ရန်",
                            subtitle = "DHAMMA AUDIO မှ ထွက်ခွာရန် (အတည်ပြုမေးမြန်းမည်)",
                            onClick = onRequestExit,
                            modifier = Modifier.testTag("settings_exit_row")
                        )
                    }
                }
            }
        }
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
                        painter = painterResource(R.drawable.buddha_app_icon),
                        contentDescription = "DHAMMA AUDIO",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text("DHAMMA AUDIO", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "v1.0.0 · မြန်မာဗုဒ္ဓဘာသာ တရားတော် အသံစုစည်းမှု",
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
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text("ကိုယ်ရေးလုံခြုံမှု", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = "အကောင့်ဝင်ရန် မလိုအပ်ပါ။ ကိုယ်ရေးအချက်အလက် စုဆောင်းခြင်းမရှိဘဲ အကြိုက်ဆုံးများ၊ Playlist နှင့် Offline တရားတော်များကို သင့်ဖုန်းအတွင်း၌သာ လုံခြုံစွာ သိမ်းဆည်းပေးပါသည်။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "• နောက်ခံအသံဖွင့်စနစ် (Screen ပိတ်ထားချိန်နှင့် Lock Screen မှ ထိန်းချုပ်နိုင်ခြင်း)\n• အင်တာနက်မလို Offline နားထောင်ရန် Download သိမ်းဆည်းနိုင်ခြင်း\n• အိပ်ချိန်သတ်မှတ်စက် (Sleep Timer)၊ အမြန်နှုန်း (0.5x–2x)၊ Shuffle နှင့် Repeat\n• မြန်မာ (Unicode) နှင့် အင်္ဂလိပ် နှစ်ဘာသာဖြင့် တရားတော်နှင့် ဆရာတော် ရှာဖွေနိုင်ခြင်း",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        aboutOpen = false
                        onContactDeveloper()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Developer ကို ဆက်သွယ်ရန်")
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
    trailingIcon: ImageVector = Icons.Filled.ChevronRight,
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
