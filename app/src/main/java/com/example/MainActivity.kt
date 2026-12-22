package com.example

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CloudSyncRepository
import com.example.data.CloudVaultNote
import com.example.data.ShakeDetector
import com.example.data.UserAccountProfile
import com.example.data.attemptAutoSignIn
import com.example.data.VaultContact
import com.example.data.VaultNote
import com.example.data.VaultPhoto
import com.example.data.VaultSecret
import com.example.ui.theme.CalcVaultTheme
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultCyanBright
import com.example.ui.theme.VaultCyanContainer
import com.example.ui.theme.VaultTextPrimary
import com.example.ui.theme.VaultTextSecondary
import com.example.ui.vault.ContactEditorSheet
import com.example.ui.vault.ContactsTabScreen
import com.example.ui.vault.DeviceContactsImportSheet
import com.example.ui.vault.IntruderGalleryScreen
import com.example.ui.vault.LoginsTabScreen
import com.example.ui.vault.LoginScreen
import com.example.ui.vault.NoteEditorSheet
import com.example.ui.vault.NotesTabScreen
import com.example.ui.vault.PhotosTabScreen
import com.example.ui.vault.PrivateAudioVaultScreen
import com.example.ui.vault.PrivateBrowserScreen
import com.example.ui.vault.SecretEditorSheet
import com.example.ui.vault.SettingsTabScreen
import com.example.ui.vault.VaultTab
import com.example.ui.vault.VaultTrashScreen
import com.example.ui.vault.VaultViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Normal private Vault Activity (android:exported="false").
 * Launched by SetupPinActivity after successful PIN setup or Calculator unlock.
 */
class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_DECOY_MODE = "extra_decoy_mode"
    }

    private val viewModel: VaultViewModel by viewModels()
    private var suppressNextAutoLock = false
    private lateinit var shakeDetector: ShakeDetector
    private var isDecoyMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        isDecoyMode = intent.getBooleanExtra(EXTRA_DECOY_MODE, false)
        shakeDetector = ShakeDetector(this) {
            if (!suppressNextAutoLock &&
                !isFinishing &&
                viewModel.securitySettings.value.shakeToLockEnabled
            ) {
                lockAndReturnToLauncher()
            }
        }

        setContent {
            CalcVaultTheme {
                val settings by viewModel.securitySettings.collectAsStateWithLifecycle()
                val allNotes by viewModel.allNotes.collectAsStateWithLifecycle()
                val filteredNotes by viewModel.filteredNotes.collectAsStateWithLifecycle()
                val photos by viewModel.photos.collectAsStateWithLifecycle()
                val allContacts by viewModel.allContacts.collectAsStateWithLifecycle()
                val filteredContacts by viewModel.filteredContacts.collectAsStateWithLifecycle()
                val trashedContacts by viewModel.trashedContacts.collectAsStateWithLifecycle()
                val allSecrets by viewModel.allSecrets.collectAsStateWithLifecycle()
                val filteredSecrets by viewModel.filteredSecrets.collectAsStateWithLifecycle()
                val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
                val selectedCategory by viewModel.selectedNoteCategory.collectAsStateWithLifecycle()
                val isImportingPhoto by viewModel.isImportingPhoto.collectAsStateWithLifecycle()
                val privateFiles by viewModel.privateFiles.collectAsStateWithLifecycle()
                val trashedFiles by viewModel.trashedFiles.collectAsStateWithLifecycle()
                val intruderPhotos by viewModel.intruderPhotos.collectAsStateWithLifecycle()

                var activeTab by rememberSaveable { mutableStateOf(VaultTab.NOTES) }
                var editingNote by remember { mutableStateOf<VaultNote?>(null) }
                var showNoteEditor by remember { mutableStateOf(false) }
                var editingContact by remember { mutableStateOf<VaultContact?>(null) }
                var showContactEditor by remember { mutableStateOf(false) }
                var showDeviceContactsSheet by remember { mutableStateOf(false) }
                var deviceContacts by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
                var pendingContactPick by remember { mutableStateOf(false) }
                var editingSecret by remember { mutableStateOf<VaultSecret?>(null) }
                var showSecretEditor by remember { mutableStateOf(false) }
                var showPrivateBrowser by rememberSaveable { mutableStateOf(false) }
                var showRecycleBin by rememberSaveable { mutableStateOf(false) }
                var showIntruderGallery by rememberSaveable { mutableStateOf(false) }
                var showVoiceNotes by rememberSaveable { mutableStateOf(false) }
                var showAccountScreen by rememberSaveable { mutableStateOf(false) }

                val coroutineScope = rememberCoroutineScope()
                val snackbarHostState = remember { SnackbarHostState() }
                val cloudSyncRepository = remember { CloudSyncRepository(applicationContext) }
                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
                var accountProfile by remember { mutableStateOf<UserAccountProfile?>(null) }
                var cloudNotes by remember { mutableStateOf<List<CloudVaultNote>>(emptyList()) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                        if (auth.currentUser == null) {
                            accountProfile = null
                            cloudNotes = emptyList()
                        }
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                // Silent auto sign-in check when signed out (non-blocking, skips silently if no saved account)
                LaunchedEffect(Unit) {
                    if (Firebase.auth.currentUser == null && !isDecoyMode) {
                        attemptAutoSignIn(
                            context = this@MainActivity,
                            credentialManager = credentialManager,
                            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                            onUnauthenticated = {},
                            scope = coroutineScope
                        )
                    }
                }

                val activeUid = currentUser?.uid?.takeIf { it.isNotBlank() }
                if (activeUid != null && !isDecoyMode) {
                    key(activeUid) {
                        LaunchedEffect(activeUid) {
                            launch {
                                cloudSyncRepository.observeAccountProfile()
                                    .catch { error ->
                                        val fsErr = generateSequence(error) { it.cause }
                                            .filterIsInstance<FirebaseFirestoreException>()
                                            .firstOrNull()
                                        if (fsErr == null && error is CancellationException) throw error
                                    }
                                    .collect { accountProfile = it }
                            }
                            launch {
                                cloudSyncRepository.observeCloudNotes()
                                    .catch { error ->
                                        val fsErr = generateSequence(error) { it.cause }
                                            .filterIsInstance<FirebaseFirestoreException>()
                                            .firstOrNull()
                                        if (fsErr == null && error is CancellationException) throw error
                                    }
                                    .collect { cloudNotes = it }
                            }
                        }
                    }
                }

                LaunchedEffect(settings.privacyScreenEnabled) {
                    if (settings.privacyScreenEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                LaunchedEffect(Unit) {
                    viewModel.snackbarEvents.collect { message ->
                        snackbarHostState.showSnackbar(message)
                    }
                }

                // Zero-permission Android Photo Picker (Play Policy compliant)
                val mediaPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
                ) { uris ->
                    suppressNextAutoLock = false
                    if (uris.isNotEmpty()) {
                        viewModel.importMedia(uris)
                    }
                }

                fun launchMediaPicker(type: ActivityResultContracts.PickVisualMedia.VisualMediaType) {
                    suppressNextAutoLock = true
                    mediaPickerLauncher.launch(PickVisualMediaRequest(type))
                }

                fun openDeviceContactsSheet() {
                    coroutineScope.launch {
                        val loaded = viewModel.loadDeviceContacts()
                        if (loaded.isEmpty()) {
                            viewModel.showMessage("No phone contacts found on this device")
                        } else {
                            deviceContacts = loaded
                            showDeviceContactsSheet = true
                        }
                    }
                }

                val pickContactLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickContact()
                ) { uri ->
                    suppressNextAutoLock = false
                    if (uri != null && !isDecoyMode) {
                        coroutineScope.launch {
                            val result = viewModel.resolvePickedContact(uri)
                            if (result == null) {
                                viewModel.showMessage("Could not read selected contact")
                            } else {
                                val (name, number) = result
                                if (number.isBlank()) {
                                    viewModel.showMessage("$name has no phone number")
                                } else {
                                    viewModel.saveContact(
                                        existingId = 0L,
                                        name = name,
                                        phone = number,
                                        note = "Imported"
                                    )
                                }
                            }
                        }
                    }
                }

                fun launchSystemContactPicker() {
                    suppressNextAutoLock = true
                    pickContactLauncher.launch(null)
                }

                val contactsPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    suppressNextAutoLock = false
                    val launchPicker = pendingContactPick
                    pendingContactPick = false
                    if (granted) {
                        if (launchPicker) {
                            launchSystemContactPicker()
                        } else {
                            openDeviceContactsSheet()
                        }
                    } else {
                        viewModel.showMessage("Contacts permission denied. You can still add contacts manually.")
                    }
                }

                fun requestSingleContactPick() {
                    if (isDecoyMode) return
                    val hasPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.READ_CONTACTS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        launchSystemContactPicker()
                    } else {
                        pendingContactPick = true
                        suppressNextAutoLock = true
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    suppressNextAutoLock = false
                    if (granted) {
                        viewModel.setIntruderSelfieEnabled(true)
                        viewModel.showMessage("Intruder Selfie enabled")
                    } else {
                        viewModel.setIntruderSelfieEnabled(false)
                        viewModel.showMessage("Camera permission denied. Intruder Selfie stays off.")
                    }
                }

                fun onIntruderSelfieToggle(enabled: Boolean) {
                    if (!enabled) {
                        viewModel.setIntruderSelfieEnabled(false)
                        return
                    }
                    val hasCamera = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasCamera) {
                        viewModel.setIntruderSelfieEnabled(true)
                    } else {
                        suppressNextAutoLock = true
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                fun requestContactsImport() {
                    if (isDecoyMode) return
                    val hasPermission = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.READ_CONTACTS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        openDeviceContactsSheet()
                    } else {
                        pendingContactPick = false
                        suppressNextAutoLock = true
                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                }

                fun openVaultMediaExternal(item: VaultPhoto, shareUri: Uri) {
                    suppressNextAutoLock = true
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(shareUri, item.mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        startActivity(viewIntent)
                    } catch (_: ActivityNotFoundException) {
                        suppressNextAutoLock = false
                        viewModel.showMessage("No app found to open this file type")
                    }
                }

                fun shareVaultMedia(item: VaultPhoto, shareUri: Uri) {
                    suppressNextAutoLock = true
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = item.mimeType
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share ${item.title}"))
                }

                fun openPrivateFileExternal(title: String, shareUri: Uri, mimeType: String) {
                    suppressNextAutoLock = true
                    val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(shareUri, mimeType)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    try {
                        startActivity(viewIntent)
                    } catch (_: ActivityNotFoundException) {
                        suppressNextAutoLock = false
                        viewModel.showMessage("No app found to open $title")
                    }
                }

                fun sharePrivateFile(title: String, shareUri: Uri, mimeType: String) {
                    suppressNextAutoLock = true
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mimeType
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Share $title"))
                }

                fun dialContact(contact: VaultContact) {
                    suppressNextAutoLock = true
                    val safeNumber = contact.phone.filter { it.isDigit() || it in charArrayOf('+', '*', '#') }
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$safeNumber"))
                    try {
                        startActivity(dialIntent)
                    } catch (_: ActivityNotFoundException) {
                        suppressNextAutoLock = false
                        viewModel.showMessage("No dialer app available")
                    }
                }

                BackHandler(
                    enabled = !showPrivateBrowser && !showRecycleBin && !showIntruderGallery && !showVoiceNotes && !showAccountScreen && activeTab != VaultTab.NOTES
                ) {
                    activeTab = VaultTab.NOTES
                }

                if (showPrivateBrowser) {
                    PrivateBrowserScreen(
                        onDownloadRequest = { url, userAgent, contentDisposition, mimetype, onStatus ->
                            if (isDecoyMode) {
                                onStatus("Downloads are disabled in decoy mode")
                            } else {
                                viewModel.downloadToVault(
                                    url = url,
                                    userAgent = userAgent,
                                    contentDisposition = contentDisposition,
                                    mimetype = mimetype,
                                    onStatus = onStatus
                                )
                            }
                        },
                        onClose = {
                            viewModel.refreshPrivateFiles()
                            showPrivateBrowser = false
                        }
                    )
                } else if (showRecycleBin) {
                    VaultTrashScreen(
                        trashedMedia = if (isDecoyMode) emptyList() else photos.filter { it.isTrashed },
                        trashedFiles = if (isDecoyMode) emptyList() else trashedFiles,
                        trashedContacts = if (isDecoyMode) emptyList() else trashedContacts,
                        onRestoreMedia = { if (!isDecoyMode) viewModel.restoreFromTrash(it) },
                        onDeleteMediaForever = { if (!isDecoyMode) viewModel.deletePhotoPermanently(it) },
                        onRestoreFile = { if (!isDecoyMode) viewModel.restorePrivateFileFromTrash(it) },
                        onDeleteFileForever = { if (!isDecoyMode) viewModel.deleteTrashedPrivateFile(it) },
                        onRestoreContact = { if (!isDecoyMode) viewModel.restoreContactFromTrash(it) },
                        onDeleteContactForever = { if (!isDecoyMode) viewModel.deleteContact(it) },
                        onEmptyAllTrash = {
                            if (!isDecoyMode) {
                                viewModel.emptyTrash()
                                viewModel.emptyTrashedContacts()
                            }
                        },
                        onBack = { showRecycleBin = false }
                    )
                } else if (showIntruderGallery) {
                    IntruderGalleryScreen(
                        photos = if (isDecoyMode) emptyList() else intruderPhotos,
                        onDeletePhoto = { if (!isDecoyMode) viewModel.deleteIntruderPhoto(it) },
                        onClearAll = { if (!isDecoyMode) viewModel.clearAllIntruderPhotos() },
                        onBack = { showIntruderGallery = false }
                    )
                } else if (showVoiceNotes) {
                    PrivateAudioVaultScreen(
                        isDecoyMode = isDecoyMode,
                        onSuppressAutoLock = { suppressNextAutoLock = it },
                        onMoveAudioToTrash = { file, onDone ->
                            if (!isDecoyMode) viewModel.moveAudioToTrash(file, onDone)
                        },
                        onBack = { showVoiceNotes = false }
                    )
                } else if (showAccountScreen) {
                    LoginScreen(
                        currentUser = currentUser,
                        accountProfile = accountProfile,
                        cloudNotes = cloudNotes,
                        localNotesCount = allNotes.size,
                        isDecoyMode = isDecoyMode,
                        onSuppressAutoLock = { suppressNextAutoLock = it },
                        onLoginSuccess = {
                            val user = Firebase.auth.currentUser
                            currentUser = user
                            if (user != null && !isDecoyMode) {
                                val resolvedName = user.displayName ?: "CalcVault User"
                                val resolvedEmail = user.email.orEmpty()
                                viewModel.saveAccountCache(resolvedName, resolvedEmail)
                                coroutineScope.launch {
                                    cloudSyncRepository.upsertAccountProfile(
                                        displayName = resolvedName,
                                        email = resolvedEmail,
                                        notesCount = allNotes.size,
                                        contactsCount = allContacts.count { !it.isTrashed },
                                        secretsCount = allSecrets.size
                                    )
                                }
                            }
                            viewModel.showMessage("Signed in with Google")
                        },
                        onBackupNotes = { onDone ->
                            val user = Firebase.auth.currentUser
                            if (user == null || isDecoyMode) {
                                onDone("Sign in first to back up notes")
                            } else {
                                coroutineScope.launch {
                                    val backupResult = cloudSyncRepository.backupNotes(allNotes)
                                    val profileResult = cloudSyncRepository.upsertAccountProfile(
                                        displayName = user.displayName ?: "CalcVault User",
                                        email = user.email.orEmpty(),
                                        notesCount = allNotes.size,
                                        contactsCount = allContacts.count { !it.isTrashed },
                                        secretsCount = allSecrets.size
                                    )
                                    if (backupResult.isSuccess && profileResult.isSuccess) {
                                        onDone("Backed up ${backupResult.getOrDefault(0)} notes to cloud")
                                    } else {
                                        val err = backupResult.exceptionOrNull()?.localizedMessage
                                            ?: profileResult.exceptionOrNull()?.localizedMessage
                                            ?: "Backup failed"
                                        onDone(err)
                                    }
                                }
                            }
                        },
                        onRestoreNotes = { onDone ->
                            if (isDecoyMode) {
                                onDone("Restore is disabled in decoy mode")
                            } else {
                                val existingKeys = allNotes.mapTo(HashSet()) { it.title.trim() to it.body.trim() }
                                var restored = 0
                                cloudNotes.forEach { cloud ->
                                    val pair = cloud.title.trim() to cloud.content.trim()
                                    if (pair !in existingKeys) {
                                        viewModel.saveNote(
                                            existingId = 0L,
                                            title = cloud.title,
                                            body = cloud.content,
                                            category = cloud.category,
                                            pinned = cloud.pinned
                                        )
                                        restored++
                                    }
                                }
                                onDone(
                                    if (restored == 0) "All cloud notes are already in your vault"
                                    else "Restored $restored notes from cloud"
                                )
                            }
                        },
                        onSignOutComplete = {
                            currentUser = null
                            accountProfile = null
                            cloudNotes = emptyList()
                            viewModel.clearAccountCache()
                            viewModel.showMessage("Signed out")
                        },
                        onSkip = { showAccountScreen = false }
                    )
                } else {
                VaultMainScaffold(
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                    onOpenBrowser = { showPrivateBrowser = true },
                    onOpenRecycleBin = {
                        viewModel.refreshPrivateFiles()
                        showRecycleBin = true
                    },
                    onLockVault = { lockAndReturnToLauncher() },
                    onFabClick = {
                        if (isDecoyMode) return@VaultMainScaffold
                        when (activeTab) {
                            VaultTab.NOTES -> {
                                editingNote = null
                                showNoteEditor = true
                            }
                            VaultTab.PHOTOS -> launchMediaPicker(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            VaultTab.CONTACTS -> {
                                editingContact = null
                                showContactEditor = true
                            }
                            VaultTab.LOGINS -> {
                                editingSecret = null
                                showSecretEditor = true
                            }
                            VaultTab.SETTINGS -> Unit
                        }
                    },
                    snackbarHostState = snackbarHostState
                ) { contentModifier ->
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        modifier = contentModifier,
                        label = "vault_tab_content"
                    ) { tab ->
                        when (tab) {
                            VaultTab.NOTES -> NotesTabScreen(
                                notes = if (isDecoyMode) emptyList() else filteredNotes,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCategorySelect = viewModel::selectNoteCategory,
                                onTogglePin = { if (!isDecoyMode) viewModel.toggleNotePinned(it) },
                                onEditNote = { note ->
                                    if (!isDecoyMode) {
                                        editingNote = note
                                        showNoteEditor = true
                                    }
                                },
                                onDeleteNote = { if (!isDecoyMode) viewModel.deleteNote(it) },
                                onOpenVoiceNotes = { showVoiceNotes = true }
                            )
                            VaultTab.PHOTOS -> PhotosTabScreen(
                                photos = if (isDecoyMode) emptyList() else photos,
                                privateFiles = if (isDecoyMode) emptyList() else privateFiles,
                                trashedFiles = if (isDecoyMode) emptyList() else trashedFiles,
                                isImporting = isImportingPhoto,
                                resolveFile = viewModel::getMediaFile,
                                resolveShareUri = viewModel::getShareUri,
                                resolveDocShareUri = viewModel::getPrivateFileShareUri,
                                resolveDocMime = viewModel::getMimeTypeForFile,
                                onImportPhotosClick = { if (!isDecoyMode) launchMediaPicker(ActivityResultContracts.PickVisualMedia.ImageOnly) },
                                onImportVideosClick = { if (!isDecoyMode) launchMediaPicker(ActivityResultContracts.PickVisualMedia.VideoOnly) },
                                onOpenMediaExternal = { item, uri -> openVaultMediaExternal(item, uri) },
                                onShareMedia = { item, uri -> shareVaultMedia(item, uri) },
                                onOpenFileExternal = { doc, uri, mime -> openPrivateFileExternal(doc.name, uri, mime) },
                                onShareFile = { doc, uri, mime -> sharePrivateFile(doc.name, uri, mime) },
                                onMovePrivateFileToTrash = { if (!isDecoyMode) viewModel.movePrivateFileToTrash(it) },
                                onRestorePrivateFile = { if (!isDecoyMode) viewModel.restorePrivateFileFromTrash(it) },
                                onDeleteTrashedPrivateFile = { if (!isDecoyMode) viewModel.deleteTrashedPrivateFile(it) },
                                onMoveToTrash = { if (!isDecoyMode) viewModel.moveToTrash(it) },
                                onRestoreFromTrash = { if (!isDecoyMode) viewModel.restoreFromTrash(it) },
                                onDeletePermanently = { if (!isDecoyMode) viewModel.deletePhotoPermanently(it) },
                                onEmptyTrash = { if (!isDecoyMode) viewModel.emptyTrash() }
                            )
                            VaultTab.CONTACTS -> ContactsTabScreen(
                                contacts = if (isDecoyMode) emptyList() else filteredContacts,
                                trashedContacts = if (isDecoyMode) emptyList() else trashedContacts,
                                searchQuery = searchQuery,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onPickContactClick = { requestSingleContactPick() },
                                onImportFromPhoneClick = { requestContactsImport() },
                                onDialContact = { dialContact(it) },
                                onEditContact = { contact ->
                                    if (!isDecoyMode) {
                                        editingContact = contact
                                        showContactEditor = true
                                    }
                                },
                                onMoveContactToTrash = { if (!isDecoyMode) viewModel.moveContactToTrash(it) },
                                onRestoreContact = { if (!isDecoyMode) viewModel.restoreContactFromTrash(it) },
                                onDeleteContactForever = { if (!isDecoyMode) viewModel.deleteContact(it) },
                                onEmptyContactsTrash = { if (!isDecoyMode) viewModel.emptyTrashedContacts() },
                                onCopiedMessage = viewModel::showMessage
                            )
                            VaultTab.LOGINS -> LoginsTabScreen(
                                secrets = if (isDecoyMode) emptyList() else filteredSecrets,
                                searchQuery = searchQuery,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onEditSecret = { secret ->
                                    if (!isDecoyMode) {
                                        editingSecret = secret
                                        showSecretEditor = true
                                    }
                                },
                                onDeleteSecret = { if (!isDecoyMode) viewModel.deleteSecret(it) },
                                onCopiedMessage = viewModel::showMessage
                            )
                            VaultTab.SETTINGS -> SettingsTabScreen(
                                settings = settings,
                                isDecoyMode = isDecoyMode,
                                notesCount = if (isDecoyMode) 0 else allNotes.size,
                                photosCount = if (isDecoyMode) 0 else photos.count { !it.isTrashed },
                                contactsCount = if (isDecoyMode) 0 else allContacts.count { !it.isTrashed },
                                secretsCount = if (isDecoyMode) 0 else allSecrets.size,
                                intruderCount = if (isDecoyMode) 0 else intruderPhotos.size,
                                accountSubtitle = when {
                                    currentUser == null -> "Sign in with Google for cloud note backup"
                                    !currentUser?.email.isNullOrBlank() -> "Signed in as ${currentUser?.email}"
                                    !settings.accountEmail.isNullOrBlank() -> "Signed in as ${settings.accountEmail}"
                                    else -> "Signed in with Google"
                                },
                                onOpenAccount = { showAccountScreen = true },
                                onDisguiseToggle = viewModel::setDisguiseAsCalculator,
                                onAutoLockToggle = viewModel::setAutoLockOnBackground,
                                onShakeToLockToggle = viewModel::setShakeToLockEnabled,
                                onPrivacyScreenToggle = viewModel::setPrivacyScreenEnabled,
                                onIntruderSelfieToggle = { enabled -> onIntruderSelfieToggle(enabled) },
                                onOpenIntruderGallery = {
                                    viewModel.refreshIntruderPhotos()
                                    showIntruderGallery = true
                                },
                                onSaveDecoyPin = viewModel::saveDecoyPin,
                                onClearDecoyPin = viewModel::clearDecoyPin,
                                onSaveRecovery = viewModel::saveRecovery,
                                onChangePinClick = {
                                    suppressNextAutoLock = true
                                    val intent = Intent(this@MainActivity, SetupPinActivity::class.java).apply {
                                        putExtra(SetupPinActivity.EXTRA_CHANGE_PIN, true)
                                    }
                                    startActivity(intent)
                                },
                                onLockVaultNow = { lockAndReturnToLauncher() },
                                onResetVault = {
                                    viewModel.resetEntireVault {
                                        lockAndReturnToLauncher()
                                    }
                                }
                            )
                        }
                    }
                }

                if (showNoteEditor) {
                    NoteEditorSheet(
                        existingNote = editingNote,
                        onDismiss = { showNoteEditor = false },
                        onSave = viewModel::saveNote
                    )
                }

                if (showContactEditor) {
                    ContactEditorSheet(
                        existingContact = editingContact,
                        onDismiss = { showContactEditor = false },
                        onSave = viewModel::saveContact
                    )
                }

                if (showDeviceContactsSheet) {
                    DeviceContactsImportSheet(
                        deviceContacts = deviceContacts,
                        onDismiss = { showDeviceContactsSheet = false },
                        onImportSelected = viewModel::importDeviceContacts
                    )
                }

                if (showSecretEditor) {
                    SecretEditorSheet(
                        existingSecret = editingSecret,
                        onDismiss = { showSecretEditor = false },
                        onSave = viewModel::saveSecret
                    )
                }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        suppressNextAutoLock = false
        shakeDetector.start()
    }

    override fun onPause() {
        super.onPause()
        shakeDetector.stop()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations &&
            !suppressNextAutoLock &&
            !isFinishing &&
            viewModel.securitySettings.value.autoLockOnBackground &&
            viewModel.securitySettings.value.isPinSet
        ) {
            lockAndReturnToLauncher()
        }
    }

    private fun lockAndReturnToLauncher() {
        val intent = Intent(this, SetupPinActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultMainScaffold(
    activeTab: VaultTab,
    onTabSelected: (VaultTab) -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onLockVault: () -> Unit,
    onFabClick: () -> Unit,
    snackbarHostState: SnackbarHostState,
    content: @Composable (Modifier) -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useRail = maxWidth >= 600.dp

        val innerScaffold: @Composable (Modifier) -> Unit = { scaffoldModifier ->
            Scaffold(
                modifier = scaffoldModifier,
                containerColor = ObsidianBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = ObsidianBackground,
                                titleContentColor = VaultTextPrimary
                            ),
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.app_logo),
                                        contentDescription = stringResource(R.string.logo_content_description),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(
                                        text = "CalcVault",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = VaultTextPrimary
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = onOpenBrowser,
                                    modifier = Modifier.testTag("top_private_browser_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Language,
                                        contentDescription = "Private browser",
                                        tint = VaultCyanBright
                                    )
                                }
                                IconButton(
                                    onClick = onOpenRecycleBin,
                                    modifier = Modifier.testTag("top_recycle_bin_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteSweep,
                                        contentDescription = "Recycle bin",
                                        tint = VaultCyanBright
                                    )
                                }
                                IconButton(
                                    onClick = onLockVault,
                                    modifier = Modifier.testTag("top_lock_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Lock vault",
                                        tint = VaultCyanBright
                                    )
                                }
                            }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            VaultCyan.copy(alpha = 0.05f),
                                            VaultCyan.copy(alpha = 0.75f),
                                            VaultCyan.copy(alpha = 0.05f)
                                        )
                                    )
                                )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = CharcoalSurface,
                            tonalElevation = 0.dp
                        ) {
                            VaultTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onTabSelected(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VaultCyanBright,
                                        selectedTextColor = VaultCyanBright,
                                        indicatorColor = VaultCyanContainer,
                                        unselectedIconColor = VaultTextSecondary,
                                        unselectedTextColor = VaultTextSecondary
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (activeTab != VaultTab.SETTINGS) {
                        FloatingActionButton(
                            onClick = onFabClick,
                            containerColor = VaultCyan,
                            contentColor = ObsidianBackground,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("vault_fab_add")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = when (activeTab) {
                                    VaultTab.NOTES -> "Add note"
                                    VaultTab.PHOTOS -> "Import media"
                                    VaultTab.CONTACTS -> "Add contact"
                                    VaultTab.LOGINS -> "Add login"
                                    VaultTab.SETTINGS -> "Add"
                                }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                content(Modifier.fillMaxSize().padding(innerPadding))
            }
        }

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = CharcoalSurface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    VaultTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onTabSelected(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = VaultCyanBright,
                                selectedTextColor = VaultCyanBright,
                                indicatorColor = VaultCyanContainer,
                                unselectedIconColor = VaultTextSecondary,
                                unselectedTextColor = VaultTextSecondary
                            )
                        )
                    }
                }
                innerScaffold(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            innerScaffold(Modifier.fillMaxSize())
        }
    }
}

private fun tabIcon(tab: VaultTab, selected: Boolean) = when (tab) {
    VaultTab.NOTES -> if (selected) Icons.Filled.NoteAlt else Icons.Outlined.NoteAlt
    VaultTab.PHOTOS -> if (selected) Icons.Filled.PhotoLibrary else Icons.Outlined.PhotoLibrary
    VaultTab.CONTACTS -> if (selected) Icons.Filled.Contacts else Icons.Outlined.Contacts
    VaultTab.LOGINS -> if (selected) Icons.Filled.Key else Icons.Outlined.Key
    VaultTab.SETTINGS -> if (selected) Icons.Filled.Shield else Icons.Outlined.Shield
}
