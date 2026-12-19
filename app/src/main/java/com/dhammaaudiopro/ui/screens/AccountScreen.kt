package com.dhammaaudiopro.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dhammaaudiopro.data.model.AccountUser
import com.dhammaaudiopro.data.model.StorageUsageSummary
import com.dhammaaudiopro.data.model.SyncStateType
import com.dhammaaudiopro.data.model.SyncStatusUiState
import com.dhammaaudiopro.ui.components.AnimatedActionIconTile
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaAtmosphericBackdrop
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.components.formatBytes
import com.dhammaaudiopro.ui.components.formatNumber
import com.dhammaaudiopro.ui.theme.CardCoolWhite
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import com.dhammaaudiopro.ui.theme.HairlineTeal
import com.dhammaaudiopro.ui.theme.InkCharcoal
import com.dhammaaudiopro.ui.theme.MistSurface
import com.dhammaaudiopro.ui.theme.SlateSecondary
import com.dhammaaudiopro.ui.theme.WarmGoldAccent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountScreen(
    accountUser: AccountUser,
    syncStatus: SyncStatusUiState,
    storageUsage: StorageUsageSummary,
    isOnline: Boolean,
    onClose: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchAccount: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
    onConfirmMigrateGuestData: () -> Unit,
    onDismissGuestMigrationPrompt: () -> Unit,
    onClearCache: () -> Unit,
    onManageDownloads: () -> Unit,
    onClearLocalUserData: () -> Unit,
    onDeleteCloudData: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    BackHandler(onBack = onClose)

    var confirmClearLocal by remember { mutableStateOf(false) }
    var confirmDeleteCloud by remember { mutableStateOf(false) }
    var confirmDeleteAccount by remember { mutableStateOf(false) }

    DhammaAtmosphericBackdrop(
        modifier = Modifier
            .fillMaxSize()
            .testTag("account_screen_root")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Bar
                item(key = "account_top_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedActionIconTile(
                            onClick = onClose,
                            modifier = Modifier.testTag("account_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "နောက်သို့",
                                tint = InkCharcoal,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ကျွန်ုပ်၏အကောင့်နှင့် Cloud Sync",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = InkCharcoal
                            )
                            Text(
                                text = if (accountUser.isSignedIn) "Google Account ချိတ်ဆက်ထားသည်" else "Guest Mode (ဖုန်းအတွင်းသာ)",
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateSecondary
                            )
                        }
                    }
                }

                // 1. Account Identity Card (Signed-In vs Guest)
                item(key = "account_profile_card") {
                    DhammaEmbossedCard(shapeRadius = 22.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                if (accountUser.isSignedIn && accountUser.photoUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(accountUser.photoUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = accountUser.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .border(2.dp, DeepTealPrimary.copy(alpha = 0.35f), CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        DeepTealPrimary.copy(alpha = 0.16f),
                                                        WarmGoldAccent.copy(alpha = 0.22f)
                                                    )
                                                )
                                            )
                                            .border(1.5.dp, HairlineTeal, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (accountUser.isSignedIn) Icons.Rounded.Person else Icons.Rounded.AccountCircle,
                                            contentDescription = null,
                                            tint = DeepTealPrimary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (accountUser.isSignedIn) {
                                            accountUser.displayName.ifBlank { "Google Account အသုံးပြုသူ" }
                                        } else {
                                            "Guest Mode (အကောင့်မဝင်ရသေးပါ)"
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.testTag("account_display_name")
                                    )
                                    Text(
                                        text = if (accountUser.isSignedIn) {
                                            accountUser.email.ifBlank { "Google Account ချိတ်ဆက်ပြီး" }
                                        } else {
                                            "Google Account ဖြင့် ဝင်ရောက်ပါက အကြိုက်ဆုံး၊ Playlist၊ Bookmark နှင့် ဖတ်ရှုမှုမှတ်တမ်းများကို Cloud တွင် လုံခြုံစွာ သိမ်းဆည်းနိုင်ပါသည်"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateSecondary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!accountUser.isSignedIn) {
                                DhammaRaisedButton(
                                    text = "Google Account ဖြင့် ဝင်ရောက်ရန်",
                                    icon = Icons.Rounded.Login,
                                    onClick = onSignIn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("account_google_sign_in_button")
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DhammaEmbossedSecondaryButton(
                                        text = "အကောင့်ပြောင်းမည်",
                                        icon = Icons.Rounded.SwapHoriz,
                                        onClick = onSwitchAccount,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_switch_button")
                                    )
                                    DhammaEmbossedSecondaryButton(
                                        text = "ထွက်မည်",
                                        icon = Icons.AutoMirrored.Rounded.Logout,
                                        iconTint = DangerCrimson,
                                        onClick = onSignOut,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_sign_out_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Guest Data Migration Prompt Banner (when signing in with pre-existing local guest items)
                if (accountUser.isSignedIn && syncStatus.hasGuestDataPendingPrompt && syncStatus.guestItemsCount > 0) {
                    item(key = "guest_migration_banner") {
                        DhammaEmbossedCard(
                            shapeRadius = 20.dp,
                            highlighted = true,
                            modifier = Modifier.testTag("account_guest_migration_card")
                        ) {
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
                                        icon = Icons.Rounded.MergeType,
                                        tone = BadgeTone.SUNSET_GRADIENT,
                                        size = 40.dp,
                                        iconSize = 20.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Guest ဒေတာ ${formatNumber(syncStatus.guestItemsCount)} ခု တွေ့ရှိပါသည်",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkCharcoal
                                        )
                                        Text(
                                            text = "အကောင့်မဝင်မီ ဖုန်းထဲတွင် သိမ်းဆည်းထားသော အကြိုက်ဆုံးနှင့် မှတ်တမ်းများကို ဤ Google Account ထဲသို့ ပေါင်းစည်းလိုပါသလား?",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateSecondary
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DhammaRaisedButton(
                                        text = "ပေါင်းစည်းမည် (${formatNumber(syncStatus.guestItemsCount)})",
                                        icon = Icons.Rounded.CheckCircle,
                                        onClick = onConfirmMigrateGuestData,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_merge_guest_button")
                                    )
                                    DhammaEmbossedSecondaryButton(
                                        text = "သီးခြားထားမည်",
                                        onClick = onDismissGuestMigrationPrompt,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_keep_separate_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Cloud Backup, Sync & Restore Card
                item(key = "cloud_sync_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Cloud Backup & Sync",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepTealPrimary
                        )
                        DhammaEmbossedCard(shapeRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SyncStatusHeaderRow(
                                    syncStatus = syncStatus,
                                    isOnline = isOnline
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val syncTimeText = if (syncStatus.lastSyncAt > 0L) {
                                        formatAccountTimestamp(syncStatus.lastSyncAt)
                                    } else "မလုပ်ရသေးပါ"
                                    val backupTimeText = if (syncStatus.lastBackupAt > 0L) {
                                        formatAccountTimestamp(syncStatus.lastBackupAt)
                                    } else "မလုပ်ရသေးပါ"

                                    AccountMetaLine("နောက်ဆုံး Sync အချိန်", syncTimeText)
                                    AccountMetaLine("နောက်ဆုံး Manual Backup", backupTimeText)
                                    if (syncStatus.pendingSummary.totalCount > 0) {
                                        AccountMetaLine(
                                            label = "Sync စောင့်ဆိုင်းနေသည်",
                                            value = "${formatNumber(syncStatus.pendingSummary.totalCount)} ခု " +
                                                "(အကြိုက်ဆုံး ${syncStatus.pendingSummary.favorites}, " +
                                                "Playlist ${syncStatus.pendingSummary.playlists}, " +
                                                "Bookmark ${syncStatus.pendingSummary.bookmarks})",
                                            highlightValue = true
                                        )
                                    }
                                    if (syncStatus.statusMessage.isNotBlank()) {
                                        Text(
                                            text = syncStatus.statusMessage,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DeepTealPrimary
                                        )
                                    }
                                    if (!syncStatus.errorMessage.isNullOrBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ErrorOutline,
                                                contentDescription = null,
                                                tint = DangerCrimson,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = syncStatus.errorMessage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DangerCrimson
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DhammaRaisedButton(
                                        text = if (syncStatus.backupInProgress) "Backup လုပ်နေသည်..." else "Backup Now",
                                        icon = Icons.Rounded.Backup,
                                        enabled = accountUser.isSignedIn && !syncStatus.backupInProgress && !syncStatus.restoreInProgress,
                                        onClick = onBackupNow,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_backup_now_button")
                                    )
                                    DhammaEmbossedSecondaryButton(
                                        text = if (syncStatus.restoreInProgress) "Restore လုပ်နေသည်..." else "Restore Data",
                                        icon = Icons.Rounded.CloudDownload,
                                        enabled = accountUser.isSignedIn && !syncStatus.backupInProgress && !syncStatus.restoreInProgress,
                                        onClick = onRestoreFromCloud,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_restore_data_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Device Storage & Cache Breakdown Card
                item(key = "storage_usage_card") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "စက်အတွင်း သိမ်းဆည်းမှုနှင့် Cache",
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepTealPrimary
                        )
                        DhammaEmbossedCard(shapeRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SacredIconBadge(
                                        icon = Icons.Rounded.Storage,
                                        tone = BadgeTone.EMERALD,
                                        size = 42.dp,
                                        iconSize = 21.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Offline စုစုပေါင်း: ${formatBytes(storageUsage.offlineTotalBytes)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkCharcoal
                                        )
                                        if (storageUsage.availableDeviceBytes > 0L) {
                                            Text(
                                                text = "စက်အတွင်း ကျန်ရှိနေရာလွတ်: ${formatBytes(storageUsage.availableDeviceBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SlateSecondary
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                AccountMetaLine("တရားအသံ (Audio)", formatBytes(storageUsage.audioBytes))
                                AccountMetaLine("ဗီဒီယို (Video)", formatBytes(storageUsage.videoBytes))
                                AccountMetaLine("တရားစာအုပ် (PDF)", formatBytes(storageUsage.pdfBytes))
                                AccountMetaLine("App Cache", formatBytes(storageUsage.cacheBytes))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DhammaEmbossedSecondaryButton(
                                        text = "Cache ရှင်းလင်း",
                                        icon = Icons.Rounded.CleaningServices,
                                        onClick = onClearCache,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_clear_cache_button")
                                    )
                                    DhammaEmbossedSecondaryButton(
                                        text = "Offline ဖိုင်များစီမံရန်",
                                        icon = Icons.Rounded.DownloadDone,
                                        onClick = onManageDownloads,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("account_manage_downloads_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Data Privacy & Danger Zone Controls
                item(key = "data_privacy_zone") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ဒေတာ ဖယ်ရှားမှုနှင့် အကောင့်ထိန်းချုပ်မှု",
                            style = MaterialTheme.typography.labelLarge,
                            color = DangerCrimson
                        )
                        DhammaEmbossedCard(shapeRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "ဖုန်းအတွင်းရှိ ကိုယ်ပိုင်ဒေတာများကိုသာ ရှင်းလင်းခြင်း (Cloud မပျက်ပါ) သို့မဟုတ် Cloud ဒေတာနှင့် အကောင့်ကို အပြီးတိုင်ဖျက်သိမ်းခြင်းကို ပြုလုပ်နိုင်ပါသည်။",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateSecondary
                                )

                                DhammaEmbossedSecondaryButton(
                                    text = "စက်အတွင်းရှိ ကိုယ်ပိုင်ဒေတာ ရှင်းမည်",
                                    icon = Icons.Rounded.DeleteOutline,
                                    onClick = { confirmClearLocal = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("account_clear_local_data_button")
                                )

                                if (accountUser.isSignedIn) {
                                    DhammaEmbossedSecondaryButton(
                                        text = "Cloud Data များသာ ဖျက်မည်",
                                        icon = Icons.Rounded.CloudOff,
                                        iconTint = DangerCrimson,
                                        textColor = DangerCrimson,
                                        onClick = { confirmDeleteCloud = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("account_delete_cloud_data_button")
                                    )

                                    DhammaRaisedButton(
                                        text = "Account နှင့် Cloud Data အပြီးတိုင်ဖျက်မည်",
                                        icon = Icons.Rounded.DeleteForever,
                                        isDestructive = true,
                                        onClick = { confirmDeleteAccount = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("account_delete_account_button")
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (confirmClearLocal) {
        AlertDialog(
            onDismissRequest = { confirmClearLocal = false },
            containerColor = CardCoolWhite,
            title = { Text("စက်အတွင်းရှိ ကိုယ်ပိုင်ဒေတာ ရှင်းမလား?") },
            text = {
                Text(
                    text = "ဖုန်းထဲရှိ အကြိုက်ဆုံး၊ Playlist၊ Bookmark နှင့် ဖတ်ရှု/နားထောင်မှု မှတ်တမ်းများကိုသာ ဖယ်ရှားပါမည်။ Cloud Backup နှင့် Offline Download ဖိုင်များ မပျက်ပါ။",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "ရှင်းလင်းမည်",
                    isDestructive = true,
                    onClick = {
                        confirmClearLocal = false
                        onClearLocalUserData()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("confirm_clear_local_data_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmClearLocal = false }) {
                    Text("မလုပ်တော့ပါ")
                }
            }
        )
    }

    if (confirmDeleteCloud) {
        AlertDialog(
            onDismissRequest = { confirmDeleteCloud = false },
            containerColor = CardCoolWhite,
            title = { Text("Cloud Data များ ဖျက်သိမ်းမလား?") },
            text = {
                Text(
                    text = "Google Account (${accountUser.email}) ၏ Cloud Firestore ပေါ်ရှိ အကြိုက်ဆုံး၊ Playlist၊ Bookmark နှင့် Backup ဒေတာများအားလုံးကို အပြီးတိုင်ဖျက်ပါမည်။",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "Cloud မှ ဖျက်မည်",
                    isDestructive = true,
                    onClick = {
                        confirmDeleteCloud = false
                        onDeleteCloudData()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("confirm_delete_cloud_data_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteCloud = false }) {
                    Text("မလုပ်တော့ပါ")
                }
            }
        )
    }

    if (confirmDeleteAccount) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAccount = false },
            containerColor = CardCoolWhite,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = DangerCrimson)
                    Text("Account အပြီးတိုင် ဖျက်သိမ်းမလား?")
                }
            },
            text = {
                Text(
                    text = "Firebase Account နှင့် Cloud ပေါ်ရှိ သင့်ကိုယ်ပိုင်ဒေတာအားလုံးကို အပြီးတိုင်ဖျက်သိမ်းပါမည်။ ဤလုပ်ဆောင်ချက်ကို ပြန်လည်ရယူ၍ မရပါ။",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "အပြီးတိုင် ဖျက်မည်",
                    isDestructive = true,
                    onClick = {
                        confirmDeleteAccount = false
                        onDeleteAccount()
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAccount = false }) {
                    Text("မလုပ်တော့ပါ")
                }
            }
        )
    }
}

@Composable
private fun SyncStatusHeaderRow(
    syncStatus: SyncStatusUiState,
    isOnline: Boolean
) {
    val (bg, fg, label, icon) = when (syncStatus.state) {
        SyncStateType.SYNCED -> QuadStyle(EmeraldDoneBg, EmeraldDone, "Cloud နှင့် Sync ပြီးပါပြီ", Icons.Rounded.CloudDone)
        SyncStateType.SYNCING -> QuadStyle(MistSurface, DeepTealPrimary, "Cloud နှင့် ချိတ်ဆက် Sync လုပ်နေသည်...", Icons.Rounded.CloudSync)
        SyncStateType.PENDING -> QuadStyle(WarmGoldAccent.copy(alpha = 0.16f), InkCharcoal, "Sync လုပ်ရန် ဒေတာကျန်ရှိနေသည်", Icons.Rounded.CloudSync)
        SyncStateType.OFFLINE -> QuadStyle(MistSurface, SlateSecondary, if (isOnline) "Sync အသင့်" else "အင်တာနက်မရှိ (Offline Queue)", Icons.Rounded.CloudOff)
        SyncStateType.ERROR -> QuadStyle(DangerCrimson.copy(alpha = 0.12f), DangerCrimson, "Sync အမှားဖြစ်ပွားနေသည်", Icons.Rounded.ErrorOutline)
        SyncStateType.GUEST -> QuadStyle(MistSurface, SlateSecondary, "Guest Mode (စက်အတွင်းသာ)", Icons.Rounded.Person)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_sync_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (syncStatus.state == SyncStateType.SYNCING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = fg
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = fg
            )
        }
    }
}

private data class QuadStyle(
    val bg: Color,
    val fg: Color,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun AccountMetaLine(
    label: String,
    value: String,
    highlightValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SlateSecondary
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (highlightValue) FontWeight.Bold else FontWeight.SemiBold
            ),
            color = if (highlightValue) DeepTealPrimary else InkCharcoal
        )
    }
}

private fun formatAccountTimestamp(ms: Long): String {
    return runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
    }.getOrDefault("")
}
