package com.example.ui.vault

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CameraFront
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VaultSecuritySettings
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary

@Composable
fun SettingsTabScreen(
    settings: VaultSecuritySettings,
    isDecoyMode: Boolean,
    notesCount: Int,
    photosCount: Int,
    contactsCount: Int,
    secretsCount: Int,
    intruderCount: Int,
    accountSubtitle: String,
    onOpenAccount: () -> Unit,
    onDisguiseToggle: (Boolean) -> Unit,
    onAutoLockToggle: (Boolean) -> Unit,
    onShakeToLockToggle: (Boolean) -> Unit,
    onPrivacyScreenToggle: (Boolean) -> Unit,
    onIntruderSelfieToggle: (Boolean) -> Unit,
    onOpenIntruderGallery: () -> Unit,
    onSaveDecoyPin: (String, (Boolean) -> Unit) -> Unit,
    onClearDecoyPin: () -> Unit,
    onSaveRecovery: (String, String) -> Unit,
    onChangePinClick: () -> Unit,
    onLockVaultNow: () -> Unit,
    onResetVault: () -> Unit
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showAdvancedSecurityDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianBackground)
                                .padding(4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo),
                                contentDescription = stringResource(R.string.logo_content_description),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CalcVault Protected",
                                style = MaterialTheme.typography.titleLarge,
                                color = VaultTextPrimary
                            )
                            Text(
                                text = if (isDecoyMode) {
                                    "Local vault locked & ready"
                                } else {
                                    "${settings.pinLength}-digit PBKDF2-SHA256 local PIN"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = VaultSuccess
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        StatBadge(label = "Notes", value = notesCount.toString(), modifier = Modifier.weight(1f))
                        StatBadge(label = "Media", value = photosCount.toString(), modifier = Modifier.weight(1f))
                        StatBadge(label = "Contacts", value = contactsCount.toString(), modifier = Modifier.weight(1f))
                        StatBadge(label = "Logins", value = secretsCount.toString(), modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        if (!isDecoyMode) {
            item {
                Text(
                    text = "Lock & Disguise",
                    style = MaterialTheme.typography.labelLarge,
                    color = VaultCyanBright,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }

            item {
                Surface(
                    color = CharcoalSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, HairlineOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        SettingToggleRow(
                            icon = Icons.Outlined.Calculate,
                            title = "Calculator Disguise",
                            subtitle = "Launch as a working calculator; enter PIN + = to unlock",
                            checked = settings.disguiseAsCalculator,
                            onCheckedChange = onDisguiseToggle,
                            testTag = "toggle_calculator_disguise"
                        )
                        HorizontalDivider(color = HairlineOutline, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingToggleRow(
                            icon = Icons.Outlined.Lock,
                            title = "Auto-lock on Background",
                            subtitle = "Require PIN again when you switch away from CalcVault",
                            checked = settings.autoLockOnBackground,
                            onCheckedChange = onAutoLockToggle,
                            testTag = "toggle_auto_lock"
                        )
                        HorizontalDivider(color = HairlineOutline, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingToggleRow(
                            icon = Icons.Outlined.PhoneAndroid,
                            title = "Shake to Lock",
                            subtitle = "Firmly shake your phone to immediately lock back to Calculator",
                            checked = settings.shakeToLockEnabled,
                            onCheckedChange = onShakeToLockToggle,
                            testTag = "toggle_shake_to_lock"
                        )
                        HorizontalDivider(color = HairlineOutline, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingToggleRow(
                            icon = Icons.Outlined.ScreenLockPortrait,
                            title = "Block Screenshots",
                            subtitle = "FLAG_SECURE hides vault from screenshots and recents",
                            checked = settings.privacyScreenEnabled,
                            onCheckedChange = onPrivacyScreenToggle,
                            testTag = "toggle_privacy_screen"
                        )
                        HorizontalDivider(color = HairlineOutline, modifier = Modifier.padding(horizontal = 16.dp))
                        SettingToggleRow(
                            icon = Icons.Outlined.CameraFront,
                            title = "Intruder Selfie",
                            subtitle = "Capture front-camera photo on wrong PIN attempt",
                            checked = settings.intruderSelfieEnabled,
                            onCheckedChange = onIntruderSelfieToggle,
                            testTag = "toggle_intruder_selfie"
                        )
                    }
                }
            }

            item {
                SettingActionCard(
                    icon = Icons.Outlined.CameraFront,
                    title = "Intruder Selfies",
                    subtitle = if (intruderCount == 0) "No failed unlock captures" else "$intruderCount captured photos",
                    onClick = onOpenIntruderGallery,
                    testTag = "intruder_gallery_row"
                )
            }

            item {
                SettingActionCard(
                    icon = Icons.Outlined.AdminPanelSettings,
                    title = "Decoy PIN & Recovery Question",
                    subtitle = buildString {
                        append(if (settings.hasDecoyPin) "Decoy PIN active" else "No Decoy PIN")
                        append("  •  ")
                        append(if (settings.hasRecoveryConfigured) "Recovery set" else "Recovery not set")
                    },
                    onClick = { showAdvancedSecurityDialog = true },
                    testTag = "decoy_recovery_row"
                )
            }

            item {
                SettingActionCard(
                    icon = Icons.Outlined.AccountCircle,
                    title = "Account & Cloud Sync",
                    subtitle = accountSubtitle,
                    onClick = onOpenAccount,
                    testTag = "account_cloud_sync_row"
                )
            }

            item {
                SettingActionCard(
                    icon = Icons.Outlined.Password,
                    title = "Change Secret PIN",
                    subtitle = "Verify your current PIN and pick a new 4–6 digit code",
                    onClick = onChangePinClick,
                    testTag = "change_pin_row"
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onLockVaultNow,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VaultCyan,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("lock_vault_now_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Security,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Lock Vault Now", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (!isDecoyMode) {
            item {
                OutlinedButton(
                    onClick = { showResetDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, VaultError.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_reset_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        tint = VaultError,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset Vault & PIN", color = VaultError)
                }
                Spacer(modifier = Modifier.height(84.dp))
            }
        }
    }

    if (showAdvancedSecurityDialog) {
        VaultSecuritySettingsDialog(
            settings = settings,
            onDismiss = { showAdvancedSecurityDialog = false },
            onSaveDecoyPin = onSaveDecoyPin,
            onClearDecoyPin = onClearDecoyPin,
            onSaveRecovery = onSaveRecovery
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Reset entire vault?") },
            text = {
                Text("All private notes, imported photos/videos, trash, contacts, logins, and your PIN will be erased permanently.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetVault()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text("Erase & Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
fun VaultSecuritySettingsDialog(
    settings: VaultSecuritySettings,
    onDismiss: () -> Unit,
    onSaveDecoyPin: (String, (Boolean) -> Unit) -> Unit,
    onClearDecoyPin: () -> Unit,
    onSaveRecovery: (String, String) -> Unit
) {
    var decoyPin by remember { mutableStateOf("") }
    var question by remember(settings.recoveryQuestion) {
        mutableStateOf(settings.recoveryQuestion ?: "What is your pet's name?")
    }
    var answer by remember { mutableStateOf("") }
    var inlineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        titleContentColor = VaultTextPrimary,
        textContentColor = VaultTextSecondary,
        title = { Text("Vault Security Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (settings.hasDecoyPin) {
                        "Fake / Decoy PIN is active (opens an empty vault). Enter a new code to replace it."
                    } else {
                        "Fake / Decoy PIN (opens an empty vault)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (settings.hasDecoyPin) VaultSuccess else VaultTextSecondary
                )
                OutlinedTextField(
                    value = decoyPin,
                    onValueChange = {
                        if (it.length <= 6 && it.all(Char::isDigit)) {
                            decoyPin = it
                            inlineError = null
                        }
                    },
                    label = { Text("Decoy PIN (4–6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultCyan,
                        unfocusedBorderColor = HairlineOutline
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("decoy_pin_input")
                )
                if (settings.hasDecoyPin) {
                    TextButton(onClick = onClearDecoyPin) {
                        Text("Remove Decoy PIN", color = VaultError)
                    }
                }

                HorizontalDivider(color = HairlineOutline)

                Text(
                    text = "Forgot PIN Recovery",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Security Question") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultCyan,
                        unfocusedBorderColor = HairlineOutline
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("recovery_question_input")
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = {
                        answer = it
                        inlineError = null
                    },
                    label = { Text("Secret Answer") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = VaultCyan,
                        unfocusedBorderColor = HairlineOutline
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("recovery_answer_input")
                )

                inlineError?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = VaultError)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hasDecoyInput = decoyPin.isNotEmpty()
                    val hasRecoveryInput = question.isNotBlank() && answer.isNotBlank()

                    if (hasDecoyInput && decoyPin.length !in 4..6) {
                        inlineError = "Decoy PIN must be 4 to 6 digits."
                        return@Button
                    }

                    if (hasRecoveryInput) {
                        onSaveRecovery(question, answer)
                    }

                    if (hasDecoyInput) {
                        onSaveDecoyPin(decoyPin) { ok ->
                            if (ok) onDismiss()
                            else inlineError = "Decoy PIN cannot match your real PIN."
                        }
                    } else {
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VaultCyan,
                    contentColor = ObsidianBackground
                ),
                modifier = Modifier.testTag("save_advanced_security_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VaultTextSecondary)
            }
        }
    )
}

@Composable
private fun SettingActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = VaultCyanContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VaultCyanBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VaultTextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = VaultTextSecondary
            )
        }
    }
}

@Composable
private fun StatBadge(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = GraphiteSurfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = VaultCyanBright
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VaultTextSecondary
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            color = GraphiteSurfaceVariant,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (checked) VaultCyanBright else VaultTextSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = VaultTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = VaultTextSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBackground,
                checkedTrackColor = VaultCyan,
                uncheckedThumbColor = VaultTextSecondary,
                uncheckedTrackColor = GraphiteSurfaceVariant
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
