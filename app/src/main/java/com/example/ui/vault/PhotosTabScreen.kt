package com.example.ui.vault

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.VaultPhoto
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class MediaFilter(val label: String) {
    ALL("All"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    FILES("Files"),
    TRASH("Trash")
}

@Composable
fun PhotosTabScreen(
    photos: List<VaultPhoto>,
    privateFiles: List<File>,
    trashedFiles: List<File>,
    isImporting: Boolean,
    resolveFile: (VaultPhoto) -> File?,
    resolveShareUri: (VaultPhoto) -> Uri?,
    resolveDocShareUri: (File) -> Uri?,
    resolveDocMime: (File) -> String,
    onImportPhotosClick: () -> Unit,
    onImportVideosClick: () -> Unit,
    onOpenMediaExternal: (VaultPhoto, Uri) -> Unit,
    onShareMedia: (VaultPhoto, Uri) -> Unit,
    onOpenFileExternal: (File, Uri, String) -> Unit,
    onShareFile: (File, Uri, String) -> Unit,
    onMovePrivateFileToTrash: (File) -> Unit,
    onRestorePrivateFile: (File) -> Unit,
    onDeleteTrashedPrivateFile: (File) -> Unit,
    onMoveToTrash: (VaultPhoto) -> Unit,
    onRestoreFromTrash: (VaultPhoto) -> Unit,
    onDeletePermanently: (VaultPhoto) -> Unit,
    onEmptyTrash: () -> Unit
) {
    var filter by remember { mutableStateOf(MediaFilter.ALL) }
    var viewingMedia by remember { mutableStateOf<VaultPhoto?>(null) }
    var viewingFile by remember { mutableStateOf<File?>(null) }
    var pendingDelete by remember { mutableStateOf<VaultPhoto?>(null) }
    var pendingTrashFile by remember { mutableStateOf<File?>(null) }
    var pendingDeleteTrashedFile by remember { mutableStateOf<File?>(null) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }

    val activeItems = remember(photos) { photos.filter { !it.isTrashed } }
    val trashedItems = remember(photos) { photos.filter { it.isTrashed } }
    val totalTrashCount = trashedItems.size + trashedFiles.size
    val photoCount = remember(activeItems) { activeItems.count { !it.isVideo } }
    val videoCount = remember(activeItems) { activeItems.count { it.isVideo } }
    val filteredItems = remember(activeItems, trashedItems, filter) {
        when (filter) {
            MediaFilter.ALL -> activeItems
            MediaFilter.PHOTOS -> activeItems.filter { !it.isVideo }
            MediaFilter.VIDEOS -> activeItems.filter { it.isVideo }
            MediaFilter.FILES -> emptyList()
            MediaFilter.TRASH -> trashedItems
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, HairlineOutline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (filter) {
                                MediaFilter.TRASH -> "$totalTrashCount items in Trash"
                                MediaFilter.FILES -> "${privateFiles.size} private files"
                                else -> "$photoCount photos · $videoCount videos · ${privateFiles.size} files"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = VaultTextPrimary
                        )
                        Text(
                            text = when (filter) {
                                MediaFilter.TRASH -> "Restore deleted items or erase them forever"
                                MediaFilter.FILES -> "Files saved privately from the browser"
                                else -> "Locked in private storage via FileProvider"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultTextSecondary
                        )
                    }
                    if (isImporting) {
                        CircularProgressIndicator(
                            color = VaultCyanBright,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (filter == MediaFilter.TRASH && totalTrashCount > 0) {
                        TextButton(
                            onClick = { showEmptyTrashConfirm = true },
                            modifier = Modifier.testTag("empty_trash_button")
                        ) {
                            Text("Empty", color = VaultError)
                        }
                    }
                }
                if (filter != MediaFilter.TRASH && filter != MediaFilter.FILES) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onImportPhotosClick,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VaultCyanContainer,
                                contentColor = VaultCyanBright
                            ),
                            border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("import_photos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Photo")
                        }
                        Button(
                            onClick = onImportVideosClick,
                            enabled = !isImporting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GraphiteSurfaceVariant,
                                contentColor = VaultTextPrimary
                            ),
                            border = BorderStroke(1.dp, HairlineOutline),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f).testTag("import_videos_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Videocam,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Video")
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            MediaFilter.entries.forEach { option ->
                val selected = filter == option
                val label = when {
                    option == MediaFilter.TRASH && totalTrashCount > 0 -> "Trash ($totalTrashCount)"
                    option == MediaFilter.FILES && privateFiles.isNotEmpty() -> "Files (${privateFiles.size})"
                    else -> option.label
                }
                FilterChip(
                    selected = selected,
                    onClick = { filter = option },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (option == MediaFilter.TRASH) VaultError.copy(alpha = 0.22f) else VaultCyanContainer,
                        selectedLabelColor = if (option == MediaFilter.TRASH) VaultError else VaultCyanBright,
                        containerColor = GraphiteSurfaceVariant,
                        labelColor = VaultTextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = HairlineOutline,
                        selectedBorderColor = if (option == MediaFilter.TRASH) VaultError else VaultCyan
                    ),
                    modifier = Modifier.testTag("media_filter_${option.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filter == MediaFilter.FILES) {
            if (privateFiles.isEmpty()) {
                VaultEmptyState(
                    icon = Icons.Outlined.Description,
                    title = "No private files yet",
                    subtitle = "Files downloaded from the Private Browser are stored safely in vault_files and appear here."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(privateFiles, key = { it.name }) { doc ->
                        val docUri = remember(doc.name, doc.lastModified()) { resolveDocShareUri(doc) }
                        val docMime = remember(doc.name) { resolveDocMime(doc) }
                        val sizeText = remember(doc.length()) {
                            val kb = (doc.length() / 1024L).coerceAtLeast(1L)
                            if (kb >= 1024L) String.format(Locale.getDefault(), "%.1f MB", kb / 1024f) else "$kb KB"
                        }
                        val dateText = remember(doc.lastModified()) {
                            SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(doc.lastModified()))
                        }
                        val isPreviewableMedia = remember(doc.name) {
                            doc.extension.lowercase() in setOf(
                                "jpg", "jpeg", "png", "webp", "gif", "heic", "heif",
                                "mp4", "mkv", "mov", "3gp", "webm"
                            )
                        }
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, HairlineOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = isPreviewableMedia || docUri != null) {
                                    if (isPreviewableMedia) {
                                        viewingFile = doc
                                    } else if (docUri != null) {
                                        onOpenFileExternal(doc, docUri, docMime)
                                    }
                                }
                                .testTag("private_file_card_${doc.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = VaultCyanContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = VaultCyanBright,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$sizeText · $dateText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultTextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (docUri != null) {
                                    IconButton(
                                        onClick = { onOpenFileExternal(doc, docUri, docMime) },
                                        modifier = Modifier.testTag("open_file_${doc.name}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.OpenInNew,
                                            contentDescription = "Open file",
                                            tint = VaultTextPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onShareFile(doc, docUri, docMime) },
                                        modifier = Modifier.testTag("share_file_${doc.name}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = "Share file",
                                            tint = VaultCyanBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { pendingTrashFile = doc },
                                    modifier = Modifier.testTag("delete_file_${doc.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Move file to trash",
                                        tint = VaultError,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (filteredItems.isEmpty() && !(filter == MediaFilter.TRASH && trashedFiles.isNotEmpty())) {
            VaultEmptyState(
                icon = if (filter == MediaFilter.TRASH) Icons.Outlined.RestoreFromTrash else Icons.Outlined.PermMedia,
                title = when (filter) {
                    MediaFilter.ALL -> "Your media vault is empty"
                    MediaFilter.PHOTOS -> "No private photos yet"
                    MediaFilter.VIDEOS -> "No private videos yet"
                    MediaFilter.FILES -> "No private files yet"
                    MediaFilter.TRASH -> "Trash is empty"
                },
                subtitle = when (filter) {
                    MediaFilter.TRASH -> "Deleted photos, videos, and files appear here so you can restore them anytime."
                    MediaFilter.FILES -> "Files downloaded from the Private Browser appear here."
                    else -> "Tap + Photo or + Video to lock private media using the zero-permission Android Photo Picker."
                }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredItems, key = { it.id }) { item ->
                    val file = remember(item.fileName, item.mediaType, item.isTrashed) { resolveFile(item) }
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (item.isTrashed) VaultError.copy(alpha = 0.45f) else HairlineOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clickable { viewingMedia = item }
                            .testTag("media_tile_${item.id}")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (item.isVideo) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                listOf(CharcoalSurface, VaultCyanContainer.copy(alpha = 0.65f))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        color = ObsidianBackground.copy(alpha = 0.72f),
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, VaultCyan.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Video",
                                                tint = VaultCyanBright,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                AsyncImage(
                                    model = file,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (item.isTrashed) {
                                Surface(
                                    color = ObsidianBackground.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = "Trash",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VaultError,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                                        )
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VaultTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (filter == MediaFilter.TRASH && trashedFiles.isNotEmpty()) {
                    items(
                        items = trashedFiles,
                        key = { "trashed_file_${it.name}" },
                        span = { GridItemSpan(maxLineSpan) }
                    ) { doc ->
                        val sizeText = remember(doc.length()) {
                            val kb = (doc.length() / 1024L).coerceAtLeast(1L)
                            if (kb >= 1024L) String.format(Locale.getDefault(), "%.1f MB", kb / 1024f) else "$kb KB"
                        }
                        Surface(
                            color = CharcoalSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, VaultError.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("trashed_file_card_${doc.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = VaultError.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = VaultError,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "In Trash · $sizeText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VaultError,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { onRestorePrivateFile(doc) },
                                    modifier = Modifier.testTag("restore_file_${doc.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestoreFromTrash,
                                        contentDescription = "Restore file",
                                        tint = VaultSuccess,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { pendingDeleteTrashedFile = doc },
                                    modifier = Modifier.testTag("delete_forever_file_${doc.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteForever,
                                        contentDescription = "Delete file permanently",
                                        tint = VaultError,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingMedia?.let { item ->
        val file = remember(item.fileName, item.mediaType, item.isTrashed) { resolveFile(item) }
        val shareUri = remember(item.fileName, item.mediaType, item.isTrashed) { resolveShareUri(item) }
        val dateText = remember(item.addedAt) {
            SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(item.addedAt))
        }
        val sizeText = remember(item.sizeBytes) {
            val kb = (item.sizeBytes / 1024L).coerceAtLeast(1L)
            if (kb >= 1024L) String.format(Locale.getDefault(), "%.1f MB", kb / 1024f) else "$kb KB"
        }

        Dialog(
            onDismissRequest = { viewingMedia = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            InAppMediaViewer(
                file = file,
                title = item.title,
                videoUri = if (!item.isTrashed) shareUri else null,
                isVideoOverride = item.isVideo && !item.isTrashed,
                footerText = if (item.isTrashed) "In Trash  •  $sizeText" else "$dateText  •  $sizeText",
                isTrashed = item.isTrashed,
                onOpenExternal = shareUri?.let { uri -> { onOpenMediaExternal(item, uri) } },
                onShare = shareUri?.let { uri -> { onShareMedia(item, uri) } },
                onRestore = {
                    onRestoreFromTrash(item)
                    viewingMedia = null
                },
                onDelete = { pendingDelete = item },
                onClose = { viewingMedia = null }
            )
        }
    }

    viewingFile?.let { doc ->
        val docUri = remember(doc.name, doc.lastModified()) { resolveDocShareUri(doc) }
        val docMime = remember(doc.name) { resolveDocMime(doc) }
        val dateText = remember(doc.lastModified()) {
            SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(doc.lastModified()))
        }
        val sizeText = remember(doc.length()) {
            val kb = (doc.length() / 1024L).coerceAtLeast(1L)
            if (kb >= 1024L) String.format(Locale.getDefault(), "%.1f MB", kb / 1024f) else "$kb KB"
        }

        Dialog(
            onDismissRequest = { viewingFile = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            InAppMediaViewer(
                file = doc,
                title = doc.name,
                videoUri = docUri,
                footerText = "$dateText  •  $sizeText",
                isTrashed = false,
                onOpenExternal = docUri?.let { uri -> { onOpenFileExternal(doc, uri, docMime) } },
                onShare = docUri?.let { uri -> { onShareFile(doc, uri, docMime) } },
                onDelete = {
                    pendingTrashFile = doc
                    viewingFile = null
                },
                onClose = { viewingFile = null }
            )
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = {
                Text(
                    if (item.isTrashed) "Delete forever?" else "Move to Trash?"
                )
            },
            text = {
                Text(
                    if (item.isTrashed) {
                        "\"${item.title}\" will be permanently erased and cannot be recovered."
                    } else {
                        "\"${item.title}\" will be moved to Trash where you can restore it anytime."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (item.isTrashed) {
                            onDeletePermanently(item)
                        } else {
                            onMoveToTrash(item)
                        }
                        if (viewingMedia?.id == item.id) viewingMedia = null
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text(if (item.isTrashed) "Delete Forever" else "Move to Trash")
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
            title = { Text("Empty Trash?") },
            text = {
                Text("All $totalTrashCount items in Trash will be permanently deleted.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showEmptyTrashConfirm = false
                        onEmptyTrash()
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

    pendingTrashFile?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingTrashFile = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Move file to Trash?") },
            text = {
                Text("\"${doc.name}\" will be moved to Trash where you can restore it anytime.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMovePrivateFileToTrash(doc)
                        pendingTrashFile = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text("Move to Trash")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTrashFile = null }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }

    pendingDeleteTrashedFile?.let { doc ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTrashedFile = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Delete file permanently?") },
            text = {
                Text("\"${doc.name}\" will be erased forever and cannot be recovered.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTrashedPrivateFile(doc)
                        pendingDeleteTrashedFile = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultError,
                        contentColor = ObsidianBackground
                    )
                ) {
                    Text("Delete Forever")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTrashedFile = null }) {
                    Text("Cancel", color = VaultTextSecondary)
                }
            }
        )
    }
}
