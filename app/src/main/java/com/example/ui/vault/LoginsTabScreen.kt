package com.example.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VaultSecret
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary
import java.security.SecureRandom

private val SecretCategories = listOf("Login", "Card PIN", "Wi-Fi", "Other")

@Composable
fun LoginsTabScreen(
    secrets: List<VaultSecret>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onEditSecret: (VaultSecret) -> Unit,
    onDeleteSecret: (VaultSecret) -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<VaultSecret?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search logins & secrets", color = VaultTextTertiary) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = VaultTextSecondary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = VaultTextSecondary
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CharcoalSurface,
                unfocusedContainerColor = CharcoalSurface,
                focusedBorderColor = VaultCyan,
                unfocusedBorderColor = HairlineOutline,
                focusedTextColor = VaultTextPrimary,
                unfocusedTextColor = VaultTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("logins_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (secrets.isEmpty()) {
            VaultEmptyState(
                icon = Icons.Outlined.Key,
                title = if (searchQuery.isBlank()) "No saved logins yet" else "No matching logins",
                subtitle = if (searchQuery.isBlank()) {
                    "Tap + to keep passwords, Wi-Fi keys, or card PINs locked away locally."
                } else {
                    "Try a different search keyword."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(secrets, key = { it.id }) { secret ->
                    SecretCard(
                        secret = secret,
                        onClick = { onEditSecret(secret) },
                        onDelete = { pendingDelete = secret },
                        onCopiedMessage = onCopiedMessage
                    )
                }
            }
        }
    }

    pendingDelete?.let { secret ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Delete saved login?") },
            text = { Text("\"${secret.title}\" will be permanently deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSecret(secret)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SecretCard(
    secret: VaultSecret,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    var revealed by remember(secret.id) { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("secret_card_${secret.id}")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = VaultCyanContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = secret.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultCyanBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = secret.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (secret.username.isNotBlank()) {
                        Text(
                            text = secret.username,
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete login",
                        tint = VaultTextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (secret.password.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (revealed) secret.password else "•".repeat(secret.password.length.coerceIn(6, 14)),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (revealed) VaultCyanBright else VaultTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { revealed = !revealed }) {
                        Icon(
                            imageVector = if (revealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (revealed) "Hide secret" else "Reveal secret",
                            tint = VaultTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = {
                        clipboard.setText(AnnotatedString(secret.password))
                        onCopiedMessage("Secret copied to clipboard")
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy secret",
                            tint = VaultCyanBright,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretEditorSheet(
    existingSecret: VaultSecret?,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, username: String, password: String, note: String, category: String) -> Unit
) {
    var title by remember(existingSecret) { mutableStateOf(existingSecret?.title ?: "") }
    var username by remember(existingSecret) { mutableStateOf(existingSecret?.username ?: "") }
    var password by remember(existingSecret) { mutableStateOf(existingSecret?.password ?: "") }
    var note by remember(existingSecret) { mutableStateOf(existingSecret?.note ?: "") }
    var category by remember(existingSecret) { mutableStateOf(existingSecret?.category ?: "Login") }
    var showPassword by remember { mutableStateOf(existingSecret == null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CharcoalSurface,
        contentColor = VaultTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existingSecret == null) "Add Login or Secret" else "Edit Login",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                SecretCategories.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VaultCyanContainer,
                            selectedLabelColor = VaultCyanBright
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Service or label") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth().testTag("secret_title_input")
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username / email / network") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth().testTag("secret_username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password / PIN") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    Row {
                        IconButton(onClick = { password = generateStrongPassword() }) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Generate strong password",
                                tint = VaultCyanBright
                            )
                        }
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle password visibility",
                                tint = VaultTextSecondary
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth().testTag("secret_password_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional notes") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel", color = VaultTextSecondary)
                }
                Button(
                    onClick = {
                        onSave(existingSecret?.id ?: 0L, title, username, password, note, category)
                        onDismiss()
                    },
                    enabled = title.isNotBlank() || password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultCyan,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("save_secret_button")
                ) {
                    Text("Save")
                }
            }
        }
    }
}

private fun generateStrongPassword(length: Int = 16): String {
    val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*"
    val random = SecureRandom()
    return buildString(length) {
        repeat(length) { append(chars[random.nextInt(chars.length)]) }
    }
}
