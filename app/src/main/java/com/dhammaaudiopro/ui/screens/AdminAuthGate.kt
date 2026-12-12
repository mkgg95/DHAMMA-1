package com.dhammaaudiopro.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.dhammaaudiopro.ui.components.BadgeTone
import com.dhammaaudiopro.ui.components.DhammaEmbossedCard
import com.dhammaaudiopro.ui.components.DhammaEmbossedSecondaryButton
import com.dhammaaudiopro.ui.components.DhammaRaisedButton
import com.dhammaaudiopro.ui.components.SacredIconBadge
import com.dhammaaudiopro.ui.theme.DangerCrimson
import com.dhammaaudiopro.ui.theme.DeepTealPrimary
import com.dhammaaudiopro.ui.theme.EmeraldAccent
import com.dhammaaudiopro.viewmodel.AdminUiState

@Composable
internal fun AdminAuthGate(
    state: AdminUiState,
    onCreatePrimaryAdmin: (username: String, password: String, timeoutMinutes: Int) -> Unit,
    onLogin: (username: String, password: String) -> Unit,
    onRecoverPassword: (username: String, recoveryCode: String, newPassword: String) -> Unit
) {
    var recoveryDialogOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.needsInitialSetup) {
            var username by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var confirmPassword by remember { mutableStateOf("") }
            var timeoutText by remember { mutableStateOf("30") }
            var showPass by remember { mutableStateOf(false) }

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
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column {
                            Text(
                                text = "ပထမဆုံး Admin Account သတ်မှတ်ရန်",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Website မလိုအပ်ဘဲ ဖုန်းအတွင်း PBKDF2-HMAC-SHA256 ဖြင့် လုံခြုံစွာ သိမ်းဆည်းပါမည်။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Admin Username (အနည်းဆုံး ၃ လုံး)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password (အနည်းဆုံး ၈ လုံး)") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPass = !showPass },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Password ထပ်မံအတည်ပြုပါ") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_confirm_password_input")
                    )

                    OutlinedTextField(
                        value = timeoutText,
                        onValueChange = { ch -> timeoutText = ch.filter { it.isDigit() }.take(4) },
                        label = { Text("Session Timeout (မိနစ် — ဥပမာ 30)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (password.isNotEmpty() && confirmPassword.isNotEmpty() && password != confirmPassword) {
                        Text(
                            text = "Password နှစ်ခု တူညီမှု မရှိပါ",
                            style = MaterialTheme.typography.bodySmall,
                            color = DangerCrimson
                        )
                    }

                    state.authError?.let { err ->
                        AuthErrorBanner(err)
                    }

                    val canSubmit = !state.isAuthLoading &&
                        username.trim().length >= 3 &&
                        password.length >= 8 &&
                        password == confirmPassword

                    DhammaRaisedButton(
                        text = if (state.isAuthLoading) "ဖန်တီးနေပါသည်..." else "Admin Account ဖန်တီးပြီး ဝင်မည်",
                        icon = Icons.Rounded.Security,
                        enabled = canSubmit,
                        onClick = {
                            onCreatePrimaryAdmin(
                                username.trim(),
                                password,
                                timeoutText.toIntOrNull() ?: 30
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_setup_submit_button")
                    )
                }
            }
        } else {
            var username by remember { mutableStateOf("") }
            var password by remember { mutableStateOf("") }
            var showPass by remember { mutableStateOf(false) }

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
                            icon = Icons.Rounded.Lock,
                            tone = BadgeTone.TEAL,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Column {
                            Text(
                                text = "Standalone Admin Login",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "ဤ APK အတွင်းရှိ Local Room Admin Account ဖြင့် ဝင်ရောက်ပါ။",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text("Admin Username") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPass = !showPass },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password visibility"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_password_input")
                    )

                    state.authError?.let { err ->
                        AuthErrorBanner(err)
                    }

                    if (state.isAuthLoading) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(color = DeepTealPrimary)
                        }
                    }

                    DhammaRaisedButton(
                        text = "Admin Dashboard သို့ ဝင်ရောက်မည်",
                        icon = Icons.Rounded.Lock,
                        enabled = !state.isAuthLoading && username.isNotBlank() && password.isNotBlank(),
                        onClick = { onLogin(username.trim(), password) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_login_submit_button")
                    )

                    DhammaEmbossedSecondaryButton(
                        text = "Password မေ့နေပါသလား? Recovery Code ဖြင့် ပြန်ယူရန်",
                        icon = Icons.Rounded.Key,
                        onClick = { recoveryDialogOpen = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_open_recovery_button")
                    )
                }
            }
        }
    }

    if (recoveryDialogOpen) {
        var rUser by remember { mutableStateOf("") }
        var rCode by remember { mutableStateOf("") }
        var rNewPass by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { recoveryDialogOpen = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Recovery Code ဖြင့် Password ပြန်လည်သတ်မှတ်ရန်") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Admin Account စတင်ဖန်တီးစဉ်က ရရှိခဲ့သော DHAMMA-XXXX-XXXX Code ကို ထည့်သွင်းပါ။",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rUser,
                        onValueChange = { rUser = it },
                        label = { Text("Admin Username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_recovery_username_input")
                    )
                    OutlinedTextField(
                        value = rCode,
                        onValueChange = { rCode = it },
                        label = { Text("Recovery Code (DHAMMA-XXXX-XXXX)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_recovery_code_input")
                    )
                    OutlinedTextField(
                        value = rNewPass,
                        onValueChange = { rNewPass = it },
                        label = { Text("Password အသစ် (အနည်းဆုံး ၈ လုံး)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_recovery_new_password_input")
                    )
                }
            },
            confirmButton = {
                DhammaRaisedButton(
                    text = "အတည်ပြု ပြောင်းလဲမည်",
                    enabled = rUser.isNotBlank() && rCode.isNotBlank() && rNewPass.length >= 8,
                    onClick = {
                        recoveryDialogOpen = false
                        onRecoverPassword(rUser.trim(), rCode.trim(), rNewPass)
                    },
                    modifier = Modifier.testTag("admin_recovery_submit_button")
                )
            },
            dismissButton = {
                TextButton(onClick = { recoveryDialogOpen = false }) { Text("ပိတ်ရန်") }
            }
        )
    }
}

@Composable
internal fun AdminRecoveryCodeRevealDialog(
    recoveryCode: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "တစ်ကြိမ်သာပြသမည့် Recovery Code",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ဤ Code ကို လုံခြုံသောနေရာတွင် သိမ်းဆည်းထားပါ။ Password မေ့သွားပါက ပြန်လည်ရယူရာတွင် အသုံးပြုရပါမည်။",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = recoveryCode,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                DhammaEmbossedSecondaryButton(
                    text = if (copied) "Clipboard သို့ ကူးယူပြီးပါပြီ" else "Recovery Code ကို ကူးယူရန်",
                    icon = Icons.Rounded.ContentCopy,
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("DHAMMA Admin Recovery Code", recoveryCode))
                        copied = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            DhammaRaisedButton(
                text = "သိမ်းဆည်းပြီးပါပြီ (ပိတ်ရန်)",
                onClick = onDismiss,
                modifier = Modifier.testTag("admin_recovery_reveal_dismiss")
            )
        }
    )
}

@Composable
private fun AuthErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DangerCrimson.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_auth_error_banner")
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = DangerCrimson,
            modifier = Modifier.padding(10.dp)
        )
    }
}
