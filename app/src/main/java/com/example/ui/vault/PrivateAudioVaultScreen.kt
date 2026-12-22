package com.example.ui.vault

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.theme.CharcoalSurface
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
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PrivateAudioVaultScreen(
    isDecoyMode: Boolean,
    onSuppressAutoLock: (Boolean) -> Unit,
    onMoveAudioToTrash: (File, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val audioDir = remember { File(context.filesDir, "vault_audio").apply { mkdirs() } }
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val audioFiles = remember(refreshTrigger, isDecoyMode) {
        if (isDecoyMode) emptyList()
        else audioDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var mediaRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentRecordingFile by remember { mutableStateOf<File?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingFilePath by remember { mutableStateOf<String?>(null) }
    var pendingTrashFile by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    fun stopPlayback() {
        runCatching {
            mediaPlayer?.stop()
        }
        runCatching {
            mediaPlayer?.release()
        }
        mediaPlayer = null
        playingFilePath = null
    }

    fun stopRecording() {
        val recorder = mediaRecorder
        val activeFile = currentRecordingFile
        try {
            recorder?.stop()
            recorder?.release()
        } catch (_: Exception) {
            activeFile?.delete()
            runCatching { recorder?.release() }
        } finally {
            mediaRecorder = null
            isRecording = false
            currentRecordingFile = null
            refreshTrigger++
        }
    }

    fun startRecording() {
        if (isDecoyMode) {
            Toast.makeText(context, "Recording disabled in decoy mode", Toast.LENGTH_SHORT).show()
            return
        }
        stopPlayback()
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault()).format(Date())
            val outFile = File(audioDir, "NOTE_$timeStamp.m4a")
            currentRecordingFile = outFile
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }
            mediaRecorder = recorder
            isRecording = true
        } catch (e: Exception) {
            currentRecordingFile?.delete()
            currentRecordingFile = null
            isRecording = false
            Toast.makeText(context, "Recording failed: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSuppressAutoLock(false)
        if (granted) {
            startRecording()
        } else {
            Toast.makeText(context, "Microphone permission is required to record", Toast.LENGTH_SHORT).show()
        }
    }

    fun closeSafely() {
        if (isRecording) stopRecording()
        stopPlayback()
        onBack()
    }

    BackHandler(onBack = { closeSafely() })

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) stopRecording()
            stopPlayback()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { closeSafely() },
                modifier = Modifier.testTag("voice_notes_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = VaultCyanBright
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Voice Notes Vault",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = VaultTextPrimary
                )
                Text(
                    text = "Saved privately in internal vault storage",
                    style = MaterialTheme.typography.bodySmall,
                    color = VaultTextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Recorder Card
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isRecording) VaultError.copy(alpha = 0.65f) else VaultCyan.copy(alpha = 0.35f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) VaultError.copy(alpha = 0.16f) else VaultCyanContainer)
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Outlined.GraphicEq else Icons.Outlined.Mic,
                        contentDescription = null,
                        tint = if (isRecording) VaultError else VaultCyanBright,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val mins = recordSeconds / 60
                val secs = recordSeconds % 60
                Text(
                    text = if (isRecording) {
                        String.format(Locale.getDefault(), "Recording %02d:%02d", mins, secs)
                    } else {
                        "Ready to record privately"
                    },
                    fontFamily = if (isRecording) JetBrainsMonoFamily else null,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isRecording) VaultError else VaultTextPrimary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        if (isRecording) {
                            stopRecording()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startRecording()
                            } else {
                                onSuppressAutoLock(true)
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    enabled = !isDecoyMode,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) VaultError else VaultCyan,
                        contentColor = ObsidianBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("voice_record_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRecording) "Stop & Save to Vault" else "Start Recording")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Saved Voice Notes (${audioFiles.size})",
            style = MaterialTheme.typography.labelLarge,
            color = VaultTextSecondary,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )

        if (audioFiles.isEmpty()) {
            VaultEmptyState(
                icon = Icons.Outlined.Mic,
                title = "No private recordings yet",
                subtitle = "Tap Start Recording to save AAC voice memos safely inside CalcVault."
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(audioFiles, key = { it.name }) { file ->
                    val isPlaying = playingFilePath == file.absolutePath
                    val sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                    val dateLabel = remember(file.lastModified()) {
                        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault()).format(Date(file.lastModified()))
                    }

                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isPlaying) VaultSuccess.copy(alpha = 0.6f) else HairlineOutline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("voice_note_card_${file.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (isPlaying) VaultSuccess.copy(alpha = 0.16f) else VaultCyanContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Outlined.GraphicEq else Icons.Outlined.Mic,
                                        contentDescription = null,
                                        tint = if (isPlaying) VaultSuccess else VaultCyanBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VaultTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$sizeKb KB · $dateLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VaultTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isPlaying) {
                                        stopPlayback()
                                    } else {
                                        stopPlayback()
                                        try {
                                            mediaPlayer = MediaPlayer().apply {
                                                setDataSource(file.absolutePath)
                                                prepare()
                                                setOnCompletionListener {
                                                    stopPlayback()
                                                }
                                                start()
                                            }
                                            playingFilePath = file.absolutePath
                                        } catch (_: Exception) {
                                            stopPlayback()
                                            Toast.makeText(context, "Cannot play audio", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("play_voice_note_${file.name}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop playback" else "Play recording",
                                    tint = VaultSuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingTrashFile = file },
                                modifier = Modifier.testTag("delete_voice_note_${file.name}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Move recording to trash",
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

    pendingTrashFile?.let { file ->
        AlertDialog(
            onDismissRequest = { pendingTrashFile = null },
            containerColor = CharcoalSurface,
            titleContentColor = VaultTextPrimary,
            textContentColor = VaultTextSecondary,
            title = { Text("Move voice note to Trash?") },
            text = { Text("\"${file.name}\" will be moved to the Recycle Bin where you can restore it anytime.") },
            confirmButton = {
                Button(
                    onClick = {
                        if (playingFilePath == file.absolutePath) stopPlayback()
                        onMoveAudioToTrash(file) {
                            refreshTrigger++
                        }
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
}
