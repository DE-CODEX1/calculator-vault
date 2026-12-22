package com.example.ui.vault

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VaultNote
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.GraphiteSurfaceVariant
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.theme.VaultTextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NoteCategories = listOf("All", "Personal", "Work", "Finance", "Ideas")

@Composable
fun NotesTabScreen(
    notes: List<VaultNote>,
    searchQuery: String,
    selectedCategory: String,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onTogglePin: (VaultNote) -> Unit,
    onEditNote: (VaultNote) -> Unit,
    onDeleteNote: (VaultNote) -> Unit,
    onOpenVoiceNotes: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<VaultNote?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search private notes", color = VaultTextTertiary) },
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
                .testTag("notes_search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedButton(
            onClick = onOpenVoiceNotes,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("open_voice_notes_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = null,
                tint = VaultCyanBright,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Voice Notes Vault", color = VaultCyanBright)
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            NoteCategories.forEach { category ->
                val selected = selectedCategory == category
                FilterChip(
                    selected = selected,
                    onClick = { onCategorySelect(category) },
                    label = { Text(category) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VaultCyanContainer,
                        selectedLabelColor = VaultCyanBright,
                        containerColor = GraphiteSurfaceVariant,
                        labelColor = VaultTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = HairlineOutline,
                        selectedBorderColor = VaultCyan
                    ),
                    modifier = Modifier.testTag("note_category_$category")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (notes.isEmpty()) {
            VaultEmptyState(
                icon = Icons.Outlined.NoteAlt,
                title = if (searchQuery.isBlank()) "No private notes yet" else "No matching notes",
                subtitle = if (searchQuery.isBlank()) {
                    "Tap + to store personal thoughts, recovery codes, or reminders safely on this device."
                } else {
                    "Try clearing your search filter or picking another category."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        onClick = { onEditNote(note) },
                        onTogglePin = { onTogglePin(note) },
                        onDelete = { pendingDelete = note }
                    )
                }
            }
        }
    }

    pendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Delete note?") },
            text = { Text("\"${note.title}\" will be permanently removed from your vault.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote(note)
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
private fun NoteCard(
    note: VaultNote,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (note.pinned) VaultCyan.copy(alpha = 0.55f) else HairlineOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = VaultCyanContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = VaultCyanBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = dateFormat.format(Date(note.updatedAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = VaultTextTertiary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = note.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VaultTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onTogglePin) {
                    Icon(
                        imageVector = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                        tint = if (note.pinned) VaultCyanBright else VaultTextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = VaultTextTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (note.body.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaultTextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorSheet(
    existingNote: VaultNote?,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, body: String, category: String, pinned: Boolean) -> Unit
) {
    var title by remember(existingNote) { mutableStateOf(existingNote?.title ?: "") }
    var body by remember(existingNote) { mutableStateOf(existingNote?.body ?: "") }
    var category by remember(existingNote) { mutableStateOf(existingNote?.category ?: "Personal") }
    var pinned by remember(existingNote) { mutableStateOf(existingNote?.pinned ?: false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingNote == null) "New Private Note" else "Edit Note",
                    style = MaterialTheme.typography.titleLarge,
                    color = VaultTextPrimary
                )
                IconButton(onClick = { pinned = !pinned }) {
                    Icon(
                        imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (pinned) "Unpin note" else "Pin note",
                        tint = if (pinned) VaultCyanBright else VaultTextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline,
                    focusedTextColor = VaultTextPrimary,
                    unfocusedTextColor = VaultTextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("note_title_input")
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                NoteCategories.filter { it != "All" }.forEach { cat ->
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
                value = body,
                onValueChange = { body = it },
                label = { Text("Secret note content") },
                minLines = 5,
                maxLines = 10,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VaultCyan,
                    unfocusedBorderColor = HairlineOutline,
                    focusedTextColor = VaultTextPrimary,
                    unfocusedTextColor = VaultTextPrimary
                ),
                modifier = Modifier.fillMaxWidth().testTag("note_body_input")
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
                        onSave(existingNote?.id ?: 0L, title, body, category, pinned)
                        onDismiss()
                    },
                    enabled = title.isNotBlank() || body.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultCyan,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("save_note_button")
                ) {
                    Text("Save Note")
                }
            }
        }
    }
}

@Composable
fun VaultEmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                color = VaultCyanContainer,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.35f)),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VaultCyanBright,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = VaultTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VaultTextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
