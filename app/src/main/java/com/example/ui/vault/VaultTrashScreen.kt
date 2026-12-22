package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.VaultContact
import com.example.data.VaultPhoto
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultError
import com.example.ui.theme.VaultSuccess
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import java.io.File
import java.util.Locale

private sealed class PendingTrashDelete {
    data class Media(val item: VaultPhoto) : PendingTrashDelete()
    data class Doc(val file: File) : PendingTrashDelete()
    data class Contact(val contact: VaultContact) : PendingTrashDelete()
    data object EmptyAll : PendingTrashDelete()
}

@Composable
fun VaultTrashScreen(
    trashedMedia: List<VaultPhoto>,
    trashedFiles: List<File>,
    trashedContacts: List<VaultContact>,
    onRestoreMedia: (VaultPhoto) -> Unit,
    onDeleteMediaForever: (VaultPhoto) -> Unit,
    onRestoreFile: (File) -> Unit,
    onDeleteFileForever: (File) -> Unit,
    onRestoreContact: (VaultContact) -> Unit,
    onDeleteContactForever: (VaultContact) -> Unit,
    onEmptyAllTrash: () -> Unit,
    onBack: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<PendingTrashDelete?>(null) }
    val totalCount = trashedMedia.size + trashedFiles.size + trashedContacts.size

    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("recycle_bin_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = VaultCyanBright
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Recycle Bin",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VaultTextPrimary
                )
                Text(
                    text = if (totalCount == 0) "Empty" else "$totalCount items can be restored",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
            if (totalCount > 0) {
                TextButton(
                    onClick = { pendingDelete = PendingTrashDelete.EmptyAll },
                    modifier = Modifier.testTag("recycle_bin_empty_all_button")
                ) {
                    Text("Empty All", color = VaultError)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        if (totalCount == 0) {
            VaultEmptyState(
                icon = Icons.Outlined.RestoreFromTrash,
                title = "Trash is empty",
                subtitle = "Deleted photos, videos, files, and contacts appear here so you can restore them anytime."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (trashedMedia.isNotEmpty()) {
                    item(key = "section_media") {
                        TrashSectionHeader("Media (${trashedMedia.size})")
                    }
                    items(trashedMedia, key = { "trash_media_${it.id}" }) { item ->
                        TrashRowCard(
                            icon = if (item.isVideo) Icons.Outlined.Videocam else Icons.Outlined.Photo,
                            title = item.title,
                            subtitle = "${if (item.isVideo) "Video" else "Photo"} · ${formatBytes(item.sizeBytes)}",
                            onRestore = { onRestoreMedia(item) },
                            onDelete = { pendingDelete = PendingTrashDelete.Media(item) },
                            testTag = "trash_media_card_${item.id}"
                        )
                    }
                }

                if (trashedFiles.isNotEmpty()) {
                    item(key = "section_files") {
                        TrashSectionHeader("Files (${trashedFiles.size})")
                    }
                    items(trashedFiles, key = { "trash_file_${it.name}" }) { file ->
                        TrashRowCard(
                            icon = Icons.Outlined.Description,
                            title = file.name,
                            subtitle = "Private File · ${formatBytes(file.length())}",
                            onRestore = { onRestoreFile(file) },
                            onDelete = { pendingDelete = PendingTrashDelete.Doc(file) },
                            testTag = "trash_file_card_${file.name}"
                        )
                    }
                }

                if (trashedContacts.isNotEmpty()) {
                    item(key = "section_contacts") {
                        TrashSectionHeader("Contacts (${trashedContacts.size})")
                    }
                    items(trashedContacts, key = { "trash_contact_${it.id}" }) { contact ->
                        TrashRowCard(
                            icon = Icons.Outlined.Person,
                            title = contact.name,
                            subtitle = contact.phone,
                            onRestore = { onRestoreContact(contact) },
                            onDelete = { pendingDelete = PendingTrashDelete.Contact(contact) },
                            testTag = "trash_contact_card_${contact.id}"
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        val (title, message, confirmLabel) = when (target) {
            is PendingTrashDelete.Media -> Triple(
                "Delete media forever?",
                "\"${target.item.title}\" will be permanently erased.",
                "Delete Forever"
            )
            is PendingTrashDelete.Doc -> Triple(
                "Delete file forever?",
                "\"${target.file.name}\" will be permanently erased.",
                "Delete Forever"
            )
            is PendingTrashDelete.Contact -> Triple(
                "Delete contact forever?",
                "\"${target.contact.name}\" will be permanently removed.",
                "Delete Forever"
            )
            PendingTrashDelete.EmptyAll -> Triple(
                "Empty Recycle Bin?",
                "All $totalCount trashed photos, videos, files, and contacts will be permanently erased.",
                "Empty All"
            )
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        when (target) {
                            is PendingTrashDelete.Media -> onDeleteMediaForever(target.item)
                            is PendingTrashDelete.Doc -> onDeleteFileForever(target.file)
                            is PendingTrashDelete.Contact -> onDeleteContactForever(target.contact)
                            PendingTrashDelete.EmptyAll -> onEmptyAllTrash()
                        }
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text(confirmLabel)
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
private fun TrashSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = VaultTextSecondary,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
    )
}

@Composable
private fun TrashRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    testTag: String
) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, HairlineOutline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = VaultError.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = VaultError,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VaultTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRestore) {
                Icon(
                    imageVector = Icons.Outlined.RestoreFromTrash,
                    contentDescription = "Restore $title",
                    tint = VaultSuccess,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteForever,
                    contentDescription = "Delete $title permanently",
                    tint = VaultError,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val kb = (bytes / 1024L).coerceAtLeast(1L)
    return if (kb >= 1024L) {
        String.format(Locale.getDefault(), "%.1f MB", kb / 1024f)
    } else {
        "$kb KB"
    }
}
