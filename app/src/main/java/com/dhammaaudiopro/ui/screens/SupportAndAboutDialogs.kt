package com.dhammaaudiopro.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.data.model.DhammaCatalogConstants
import com.dhammaaudiopro.data.remote.CloudAccountState
import com.dhammaaudiopro.ui.components.GlassCard
import com.dhammaaudiopro.ui.theme.EmeraldDone
import com.dhammaaudiopro.ui.theme.EmeraldDoneBg
import kotlinx.coroutines.launch

private data class FeedbackCategoryOption(
    val key: String,
    val label: String
)

private val FEEDBACK_CATEGORIES = listOf(
    FeedbackCategoryOption("bug", "အမှားအယွင်း (Bug)"),
    FeedbackCategoryOption("suggestion", "အကြံပြုချက်"),
    FeedbackCategoryOption("content", "တရားတော်တောင်းဆိုမှု"),
    FeedbackCategoryOption("other", "အထွေထွေ")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportContactDialog(
    cloudAccount: CloudAccountState,
    onDismiss: () -> Unit,
    onCopyEmail: (String) -> Unit,
    onOpenEmailIntent: (subject: String, body: String) -> Unit,
    onSignInGoogle: () -> Unit,
    onSubmitFeedback: suspend (
        senderName: String,
        senderEmail: String,
        category: String,
        subject: String,
        message: String
    ) -> Result<String>
) {
    val scope = rememberCoroutineScope()
    var senderName by remember(cloudAccount.displayName) { mutableStateOf(cloudAccount.displayName) }
    var senderEmail by remember(cloudAccount.email) { mutableStateOf(cloudAccount.email) }
    var selectedCategory by remember { mutableStateOf("suggestion") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var submittedRefId by remember { mutableStateOf<String?>(null) }

    fun buildFormattedEmailBody(): String = buildString {
        val catLabel = FEEDBACK_CATEGORIES.firstOrNull { it.key == selectedCategory }?.label ?: "Other"
        append("Category: ").append(catLabel).append('\n')
        if (senderName.isNotBlank()) append("Name: ").append(senderName.trim()).append('\n')
        if (senderEmail.isNotBlank()) append("Reply Email: ").append(senderEmail.trim()).append('\n')
        append("App Version: ").append(DhammaCatalogConstants.APP_VERSION_NAME).append("\n\n")
        append(message.trim())
    }

    AlertDialog(
        onDismissRequest = { if (!submitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text("အကူအညီနှင့် ဆက်သွယ်ရန်", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "DHAMMA AUDIO Support Center",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Direct Support Email Card
                GlassCard(
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "တရားဝင် Support Email",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = DhammaCatalogConstants.SUPPORT_EMAIL,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("support_email_text")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val emailSubject = subject.trim().ifBlank { "DHAMMA AUDIO Support" }
                                    onOpenEmailIntent(emailSubject, buildFormattedEmailBody())
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("support_open_email_button")
                            ) {
                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Email ပို့ရန်", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = { onCopyEmail(DhammaCatalogConstants.SUPPORT_EMAIL) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("support_copy_email_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ကူးယူရန်", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "အကြံပြုချက် / Bug Report ပေးပို့ရန်",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                if (submittedRefId != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldDoneBg,
                        border = BorderStroke(1.dp, EmeraldDone.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldDone,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ပေးပို့မှု အောင်မြင်ပါသည်",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = EmeraldDone
                                )
                                Text(
                                    text = "Reference ID: $submittedRefId — ကျေးဇူးတင်ပါသည်။",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FEEDBACK_CATEGORIES.forEach { cat ->
                        val selected = selectedCategory == cat.key
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat.key },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = senderName,
                    onValueChange = { senderName = it.take(100) },
                    label = { Text("အမည် (ရွေးချယ်နိုင်သည်)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = senderEmail,
                    onValueChange = { senderEmail = it.take(200) },
                    label = { Text("ပြန်လည်ဆက်သွယ်ရန် Email (ရွေးချယ်နိုင်သည်)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it.take(160)
                        formError = null
                    },
                    label = { Text("ခေါင်းစဉ် *") },
                    placeholder = { Text("ဥပမာ - အသံဖိုင်ဖွင့်မရခြင်း / တရားတော်အကြံပြုချက်") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_subject_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        message = it.take(2000)
                        formError = null
                    },
                    label = { Text("အသေးစိတ် အကြောင်းအရာ * (${message.length}/2000)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("support_message_input")
                )

                if (formError != null) {
                    Text(
                        text = formError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (!cloudAccount.isSignedIn) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Email App ဖြင့် တိုက်ရိုက်ပို့နိုင်သလို Cloud မှ တစ်ဆင့်ပို့လိုပါက Google ဖြင့် ဝင်ရောက်နိုင်ပါသည်။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onSignInGoogle,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Google အကောင့်ဖြင့် ဝင်ရောက်မည်", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !submitting,
                onClick = {
                    val cleanSubject = subject.trim()
                    val cleanMessage = message.trim()
                    if (cleanSubject.isBlank() || cleanMessage.isBlank()) {
                        formError = "ခေါင်းစဉ်နှင့် အသေးစိတ်အကြောင်းအရာကို ဖြည့်သွင်းပေးပါ။"
                        return@Button
                    }
                    if (!cloudAccount.isSignedIn) {
                        onOpenEmailIntent(
                            "DHAMMA AUDIO Support: $cleanSubject",
                            buildFormattedEmailBody()
                        )
                        return@Button
                    }
                    submitting = true
                    formError = null
                    scope.launch {
                        val res = onSubmitFeedback(
                            senderName,
                            senderEmail,
                            selectedCategory,
                            cleanSubject,
                            cleanMessage
                        )
                        submitting = false
                        res.onSuccess { refId ->
                            submittedRefId = refId
                            subject = ""
                            message = ""
                        }.onFailure { err ->
                            formError = err.localizedMessage ?: "ပေးပို့၍ မရပါ — Email ခလုတ်မှ ပေးပို့နိုင်ပါသည်။"
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("support_submit_button")
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(if (cloudAccount.isSignedIn) "Cloud ဖြင့် ပေးပို့မည်" else "Email ဖြင့် ပေးပို့မည်")
            }
        },
        dismissButton = {
            TextButton(enabled = !submitting, onClick = onDismiss) {
                Text("ပိတ်ရန်")
            }
        }
    )
}

@Composable
fun PrivacyAndTermsDialog(
    onDismiss: () -> Unit,
    onOpenSupport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PrivacyTip,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text("ကိုယ်ရေးလုံခြုံမှုနှင့် စည်းကမ်းချက်များ", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Privacy Policy, Terms & Data Usage",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PolicySectionCard(
                    icon = Icons.Rounded.PrivacyTip,
                    title = "၁။ ကိုယ်ရေးလုံခြုံမှု မူဝါဒ (Privacy Policy)",
                    body = "DHAMMA AUDIO ကို အကောင့်မဝင်ဘဲ လွတ်လပ်စွာ တရားနာယူခြင်း၊ Offline Download သိမ်းဆည်းခြင်းများ ပြုလုပ်နိုင်ပါသည်။ Google Sign-In ဖြင့် Cloud Sync ကို ရွေးချယ်အသုံးပြုမှသာ သင့် UID နှင့် ချိတ်ဆက်ပြီး Favorites, Playlists, နားထောင်မှုမှတ်တမ်းနှင့် App Settings များကို Firestore တွင် သီးသန့်လုံခြုံစွာ သိမ်းဆည်းပေးပါသည်။ ကိုယ်ရေးအချက်အလက်များကို ပြင်ပသို့ ရောင်းချခြင်း သို့မဟုတ် ကြော်ငြာအတွက် မျှဝေခြင်း လုံးဝမရှိပါ။"
                )
                PolicySectionCard(
                    icon = Icons.Rounded.DataUsage,
                    title = "၂။ ဒေတာအသုံးပြုမှုနှင့် Offline သိမ်းဆည်းမှု",
                    body = "တရားတော်အသံဖိုင်များကို တိုက်ရိုက်နားထောင်ချိန် (Streaming) နှင့် Offline Download သိမ်းဆည်းချိန်တွင်သာ အင်တာနက်ဒေတာ အသုံးပြုပါသည်။ Settings ထဲရှိ \"Wi-Fi ဖြင့်သာ Download လုပ်ရန်\" ကို ဖွင့်ထားခြင်းဖြင့် မိုဘိုင်းဒေတာကုန်ကျမှုကို ကာကွယ်နိုင်ပါသည်။ Offline ဖိုင်များကို App ၏ လုံခြုံသော သိုလှောင်မှုအတွင်း၌သာ သိမ်းဆည်းထားပါသည်။"
                )
                PolicySectionCard(
                    icon = Icons.Rounded.Description,
                    title = "၃။ အသုံးပြုမှု စည်းကမ်းချက်များ (Terms of Use)",
                    body = "DHAMMA AUDIO တွင် ပါဝင်သော မြန်မာဆရာတော်ကြီးများ၏ တရားတော်အသံဖိုင်များသည် ဓမ္မဒါန နာယူကုသိုလ်ပွားနိုင်ရန်သာ ဖြစ်ပါသည်။ စီးပွားရေးအကျိုးအမြတ်အတွက် ပြန်လည်ရောင်းချခြင်း သို့မဟုတ် အသံဖိုင်များကို ပြင်ဆင်ပြောင်းလဲဖြန့်ချိခြင်း မပြုလုပ်ရပါ။ အကူအညီ သို့မဟုတ် မူပိုင်ခွင့်ဆိုင်ရာ ဆက်သွယ်လိုပါက ${DhammaCatalogConstants.SUPPORT_EMAIL} သို့ ဆက်သွယ်နိုင်ပါသည်။"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onOpenSupport()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Support သို့ ဆက်သွယ်ရန်")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("နားလည်ပါပြီ")
            }
        }
    )
}

@Composable
private fun PolicySectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    GlassCard(shape = RoundedCornerShape(14.dp)) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
