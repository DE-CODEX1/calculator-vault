package com.example.ui.vault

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VaultContact
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary

private enum class ContactFilter(val label: String) {
    ACTIVE("Contacts"),
    TRASH("Trash")
}

@Composable
fun ContactsTabScreen(
    contacts: List<VaultContact>,
    trashedContacts: List<VaultContact>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPickContactClick: () -> Unit,
    onImportFromPhoneClick: () -> Unit,
    onDialContact: (VaultContact) -> Unit,
    onEditContact: (VaultContact) -> Unit,
    onMoveContactToTrash: (VaultContact) -> Unit,
    onRestoreContact: (VaultContact) -> Unit,
    onDeleteContactForever: (VaultContact) -> Unit,
    onEmptyContactsTrash: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    var filter by remember { mutableStateOf(ContactFilter.ACTIVE) }
    var pendingDelete by remember { mutableStateOf<VaultContact?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search secret contacts", color = VaultTextTertiary) },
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
                .testTag("contacts_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickContactClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("pick_contact_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Contacts,
                    contentDescription = null,
                    tint = VaultCyanBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Pick Contact",
                    color = VaultCyanBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onImportFromPhoneClick,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("import_device_contacts_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.PersonAddAlt,
                    contentDescription = null,
                    tint = VaultCyanBright,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Import All",
                    color = VaultCyanBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ContactFilter.entries.forEach { option ->
                val selected = filter == option
                val label = if (option == ContactFilter.TRASH && trashedContacts.isNotEmpty()) {
                    "Trash (${trashedContacts.size})"
                } else {
                    option.label
                }
                FilterChip(
                    selected = selected,
                    onClick = { filter = option },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (option == ContactFilter.TRASH) VaultError.copy(alpha = 0.22f) else VaultCyanContainer,
                        selectedLabelColor = if (option == ContactFilter.TRASH) VaultError else VaultCyanBright,
                        containerColor = GraphiteSurfaceVariant,
                        labelColor = VaultTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = HairlineOutline,
                        selectedBorderColor = if (option == ContactFilter.TRASH) VaultError else VaultCyan
                    ),
                    modifier = Modifier.testTag("contacts_filter_${option.name.lowercase()}")
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (filter == ContactFilter.TRASH && trashedContacts.isNotEmpty()) {
                TextButton(
                    onClick = { showEmptyTrashConfirm = true },
                    modifier = Modifier.testTag("empty_contacts_trash_button")
                ) {
                    Text("Empty", color = VaultError)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val displayedContacts = if (filter == ContactFilter.ACTIVE) contacts else trashedContacts
        if (displayedContacts.isEmpty()) {
            VaultEmptyState(
                icon = if (filter == ContactFilter.TRASH) Icons.Outlined.RestoreFromTrash else Icons.Outlined.Contacts,
                title = when {
                    filter == ContactFilter.TRASH -> "Contacts Trash is empty"
                    searchQuery.isBlank() -> "No secret contacts yet"
                    else -> "No matching contacts"
                },
                subtitle = when {
                    filter == ContactFilter.TRASH -> "Deleted contacts appear here so you can restore them anytime."
                    searchQuery.isBlank() -> "Tap + to hide private phone numbers inside CalcVault and dial them anytime with one tap."
                    else -> "Try a different name or phone number."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedContacts, key = { it.id }) { contact ->
                    if (filter == ContactFilter.TRASH) {
                        TrashedContactCard(
                            contact = contact,
                            onRestore = { onRestoreContact(contact) },
                            onDeleteForever = { pendingDelete = contact }
                        )
                    } else {
                        ContactCard(
                            contact = contact,
                            onDial = { onDialContact(contact) },
                            onClick = { onEditContact(contact) },
                            onDelete = { pendingDelete = contact },
                            onCopiedMessage = onCopiedMessage
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { contact ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = {
                Text(if (contact.isTrashed) "Delete contact forever?" else "Move contact to Trash?")
            },
            text = {
                Text(
                    if (contact.isTrashed) {
                        "\"${contact.name}\" will be permanently removed and cannot be recovered."
                    } else {
                        "\"${contact.name}\" will be moved to Trash where you can restore it anytime."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (contact.isTrashed) {
                            onDeleteContactForever(contact)
                        } else {
                            onMoveContactToTrash(contact)
                        }
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text(if (contact.isTrashed) "Delete Forever" else "Move to Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }

    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Empty Contacts Trash?") },
            text = { Text("All ${trashedContacts.size} contacts in Trash will be permanently deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyContactsTrash()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text("Empty Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun TrashedContactCard(
    contact: VaultContact,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit
) {
    val initial = remember(contact.name) {
        contact.name.trim().firstOrNull()?.uppercase() ?: "#"
    }
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, VaultError.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("trashed_contact_card_${contact.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(VaultError.copy(alpha = 0.14f))
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VaultError
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.phone,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultError,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRestore,
                modifier = Modifier.testTag("restore_contact_${contact.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = "Restore ${contact.name}",
                    tint = VaultSuccess,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onDeleteForever,
                modifier = Modifier.testTag("delete_forever_contact_${contact.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = "Delete ${contact.name} permanently",
                    tint = VaultError,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ContactCard(
    contact: VaultContact,
    onDial: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onCopiedMessage: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val initial = remember(contact.name) {
        contact.name.trim().firstOrNull()?.uppercase() ?: "#"
    }

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("contact_card_${contact.id}")
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(VaultCyanContainer)
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VaultCyanBright
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = VaultTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contact.phone,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultCyanBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (contact.note.isNotBlank()) {
                    Text(
                        text = contact.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultTextTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDial,
                modifier = Modifier.testTag("dial_contact_${contact.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Call,
                    contentDescription = "Dial ${contact.name}",
                    tint = VaultSuccess,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = {
                    clipboard.setText(AnnotatedString(contact.phone))
                    onCopiedMessage("Phone number copied")
                }
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = "Copy phone number",
                    tint = VaultTextSecondary,
                    modifier = Modifier.size(19.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete contact",
                    tint = VaultTextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactEditorSheet(
    existingContact: VaultContact?,
    onDismiss: () -> Unit,
    onSave: (id: Long, name: String, phone: String, note: String) -> Unit
) {
    var name by remember(existingContact) { mutableStateOf(existingContact?.name ?: "") }
    var phone by remember(existingContact) { mutableStateOf(existingContact?.phone ?: "") }
    var note by remember(existingContact) { mutableStateOf(existingContact?.note ?: "") }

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
                text = if (existingContact == null) "Add Secret Contact" else "Edit Contact",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth().testTag("contact_phone_input")
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Optional note") },
                singleLine = true,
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
                        onSave(existingContact?.id ?: 0L, name, phone, note)
                        onDismiss()
                    },
                    enabled = phone.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultCyan,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("save_contact_button")
                ) {
                    Text("Save Contact")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceContactsImportSheet(
    deviceContacts: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onImportSelected: (List<Pair<String, String>>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }

    val filtered = remember(deviceContacts, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) deviceContacts
        else deviceContacts.filter { (name, phone) ->
            name.lowercase().contains(q) || phone.lowercase().contains(q)
        }
    }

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Import Phone Contacts",
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter contacts", color = VaultTextTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline
                ),
                modifier = Modifier.fillMaxWidth()
            )
            if (filtered.isEmpty()) {
                Text(
                    text = "No phone contacts found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                ) {
                    items(filtered, key = { "${it.first}|${it.second}" }) { pair ->
                        val key = "${pair.first}|${pair.second}"
                        val checked = key in selectedKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedKeys = if (checked) selectedKeys - key else selectedKeys + key
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = VaultCyan,
                                    checkmarkColor = ObsidianBackground
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pair.first,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VaultTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pair.second,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VaultTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(color = HairlineOutline)
                    }
                }
            }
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
                        val chosen = deviceContacts.filter { "${it.first}|${it.second}" in selectedKeys }
                        onImportSelected(chosen)
                        onDismiss()
                    },
                    enabled = selectedKeys.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultCyan,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("confirm_import_contacts_button")
                ) {
                    Text("Import (${selectedKeys.size})")
                }
            }
        }
    }
}
