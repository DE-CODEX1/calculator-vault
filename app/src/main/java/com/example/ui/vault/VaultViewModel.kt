package com.example.ui.vault

import android.app.Application
import android.net.Uri
import android.provider.ContactsContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.IntruderSelfieManager
import com.example.data.PinSecurityManager
import com.example.data.VaultContact
import com.example.data.VaultDatabase
import com.example.data.VaultNote
import com.example.data.VaultPhoto
import com.example.data.VaultRepository
import com.example.data.VaultSecret
import com.example.data.VaultSecuritySettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class VaultTab(val label: String) {
    NOTES("Notes"),
    PHOTOS("Media"),
    CONTACTS("Contacts"),
    LOGINS("Logins"),
    SETTINGS("Security")
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VaultRepository(
        context = application,
        dao = VaultDatabase.getInstance(application).vaultDao()
    )
    private val securityManager = PinSecurityManager(application)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedNoteCategory = MutableStateFlow("All")
    val selectedNoteCategory: StateFlow<String> = _selectedNoteCategory.asStateFlow()

    private val _isImportingPhoto = MutableStateFlow(false)
    val isImportingPhoto: StateFlow<Boolean> = _isImportingPhoto.asStateFlow()

    private val _privateFiles = MutableStateFlow<List<File>>(emptyList())
    val privateFiles: StateFlow<List<File>> = _privateFiles.asStateFlow()

    private val _trashedFiles = MutableStateFlow<List<File>>(emptyList())
    val trashedFiles: StateFlow<List<File>> = _trashedFiles.asStateFlow()

    private val _intruderPhotos = MutableStateFlow<List<File>>(emptyList())
    val intruderPhotos: StateFlow<List<File>> = _intruderPhotos.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        refreshPrivateFiles()
        refreshIntruderPhotos()
    }

    val securitySettings: StateFlow<VaultSecuritySettings> = securityManager.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = VaultSecuritySettings()
        )

    val allNotes: StateFlow<List<VaultNote>> = repository.notes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredNotes: StateFlow<List<VaultNote>> = combine(
        repository.notes,
        _searchQuery,
        _selectedNoteCategory
    ) { notes, query, category ->
        val trimmed = query.trim().lowercase()
        notes.filter { note ->
            val matchesCategory = category == "All" || note.category == category
            val matchesQuery = trimmed.isEmpty() ||
                note.title.lowercase().contains(trimmed) ||
                note.body.lowercase().contains(trimmed)
            matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val photos: StateFlow<List<VaultPhoto>> = repository.photos
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val allSecrets: StateFlow<List<VaultSecret>> = repository.secrets
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredSecrets: StateFlow<List<VaultSecret>> = combine(
        repository.secrets,
        _searchQuery
    ) { secrets, query ->
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            secrets
        } else {
            secrets.filter { secret ->
                secret.title.lowercase().contains(trimmed) ||
                    secret.username.lowercase().contains(trimmed) ||
                    secret.category.lowercase().contains(trimmed) ||
                    secret.note.lowercase().contains(trimmed)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val allContacts: StateFlow<List<VaultContact>> = repository.contacts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val filteredContacts: StateFlow<List<VaultContact>> = combine(
        repository.contacts,
        _searchQuery
    ) { contacts, query ->
        val active = contacts.filter { !it.isTrashed }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            active
        } else {
            active.filter { contact ->
                contact.name.lowercase().contains(trimmed) ||
                    contact.phone.lowercase().contains(trimmed) ||
                    contact.note.lowercase().contains(trimmed)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val trashedContacts: StateFlow<List<VaultContact>> = combine(
        repository.contacts,
        _searchQuery
    ) { contacts, query ->
        val trashed = contacts.filter { it.isTrashed }
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            trashed
        } else {
            trashed.filter { contact ->
                contact.name.lowercase().contains(trimmed) ||
                    contact.phone.lowercase().contains(trimmed) ||
                    contact.note.lowercase().contains(trimmed)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectNoteCategory(category: String) {
        _selectedNoteCategory.value = category
    }

    fun showMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun saveAccountCache(name: String, email: String) {
        viewModelScope.launch {
            securityManager.saveAccountCache(name, email)
        }
    }

    fun clearAccountCache() {
        viewModelScope.launch {
            securityManager.clearAccountCache()
        }
    }

    fun saveNote(
        existingId: Long,
        title: String,
        body: String,
        category: String,
        pinned: Boolean
    ) {
        val cleanTitle = title.trim().ifBlank { "Untitled Note" }
        val cleanBody = body.trim()
        viewModelScope.launch {
            repository.saveNote(
                VaultNote(
                    id = existingId,
                    title = cleanTitle,
                    body = cleanBody,
                    category = category,
                    pinned = pinned
                )
            )
            _snackbarEvents.tryEmit(if (existingId == 0L) "Note saved to vault" else "Note updated")
        }
    }

    fun toggleNotePinned(note: VaultNote) {
        viewModelScope.launch {
            repository.saveNote(note.copy(pinned = !note.pinned))
        }
    }

    fun deleteNote(note: VaultNote) {
        viewModelScope.launch {
            repository.deleteNote(note.id)
            _snackbarEvents.tryEmit("Note deleted")
        }
    }

    fun importMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _isImportingPhoto.value = true
            var importedPhotos = 0
            var importedVideos = 0
            uris.forEach { uri ->
                repository.importMedia(uri).onSuccess { item ->
                    if (item.isVideo) importedVideos++ else importedPhotos++
                }
            }
            _isImportingPhoto.value = false
            val total = importedPhotos + importedVideos
            val message = when {
                total == 0 -> "Could not import selected media"
                importedVideos == 0 -> if (importedPhotos == 1) "1 photo locked inside vault" else "$importedPhotos photos locked inside vault"
                importedPhotos == 0 -> if (importedVideos == 1) "1 video locked inside vault" else "$importedVideos videos locked inside vault"
                else -> "$importedPhotos photos & $importedVideos videos locked inside vault"
            }
            _snackbarEvents.tryEmit(message)
        }
    }

    fun downloadToVault(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimetype: String?,
        onStatus: (String) -> Unit
    ) {
        onStatus("Saving privately to Vault...")
        viewModelScope.launch {
            repository.downloadToVault(url, userAgent, contentDisposition, mimetype)
                .onSuccess { message ->
                    refreshPrivateFiles()
                    onStatus(message)
                }
                .onFailure { onStatus("Download failed or blocked for safety") }
        }
    }

    fun refreshPrivateFiles() {
        viewModelScope.launch {
            _privateFiles.value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                repository.listPrivateFiles()
            }
            _trashedFiles.value = repository.listTrashedPrivateFiles()
        }
    }

    fun getPrivateFileShareUri(file: File): Uri? = repository.getPrivateFileShareUri(file)

    fun getMimeTypeForFile(file: File): String = repository.getMimeTypeForFile(file)

    fun movePrivateFileToTrash(file: File) {
        viewModelScope.launch {
            val moved = repository.movePrivateFileToTrash(file)
            refreshPrivateFiles()
            _snackbarEvents.tryEmit(if (moved) "File moved to Trash" else "Could not move file to Trash")
        }
    }

    fun moveAudioToTrash(file: File, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val moved = repository.moveAudioToTrash(file)
            refreshPrivateFiles()
            _snackbarEvents.tryEmit(if (moved) "Voice note moved to Trash" else "Could not move voice note")
            onDone()
        }
    }

    fun restorePrivateFileFromTrash(file: File) {
        viewModelScope.launch {
            val restored = repository.restorePrivateFileFromTrash(file)
            refreshPrivateFiles()
            _snackbarEvents.tryEmit(if (restored) "File restored" else "Could not restore file")
        }
    }

    fun deleteTrashedPrivateFile(file: File) {
        viewModelScope.launch {
            val deleted = repository.deleteTrashedPrivateFile(file)
            refreshPrivateFiles()
            _snackbarEvents.tryEmit(if (deleted) "File permanently deleted" else "Could not delete file")
        }
    }

    fun getMediaFile(item: VaultPhoto): File? = repository.getMediaFile(item)

    fun getShareUri(item: VaultPhoto): Uri? = repository.getShareUri(item)

    fun moveToTrash(photo: VaultPhoto) {
        viewModelScope.launch {
            repository.moveToTrash(photo)
            _snackbarEvents.tryEmit(if (photo.isVideo) "Video moved to Trash" else "Photo moved to Trash")
        }
    }

    fun restoreFromTrash(photo: VaultPhoto) {
        viewModelScope.launch {
            repository.restoreFromTrash(photo)
            _snackbarEvents.tryEmit(if (photo.isVideo) "Video restored" else "Photo restored")
        }
    }

    fun deletePhotoPermanently(photo: VaultPhoto) {
        viewModelScope.launch {
            repository.deletePhotoPermanently(photo)
            _snackbarEvents.tryEmit(if (photo.isVideo) "Video permanently deleted" else "Photo permanently deleted")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            refreshPrivateFiles()
            _snackbarEvents.tryEmit("Trash emptied")
        }
    }

    fun saveSecret(
        existingId: Long,
        title: String,
        username: String,
        password: String,
        note: String,
        category: String
    ) {
        val cleanTitle = title.trim().ifBlank { "Saved Login" }
        viewModelScope.launch {
            repository.saveSecret(
                VaultSecret(
                    id = existingId,
                    title = cleanTitle,
                    username = username.trim(),
                    password = password,
                    note = note.trim(),
                    category = category
                )
            )
            _snackbarEvents.tryEmit(if (existingId == 0L) "Login saved securely" else "Login updated")
        }
    }

    fun deleteSecret(secret: VaultSecret) {
        viewModelScope.launch {
            repository.deleteSecret(secret.id)
            _snackbarEvents.tryEmit("Login deleted")
        }
    }

    fun saveContact(existingId: Long, name: String, phone: String, note: String) {
        val cleanName = name.trim().ifBlank { "Private Contact" }
        val cleanPhone = phone.trim()
        if (cleanPhone.isEmpty()) return
        viewModelScope.launch {
            repository.saveContact(
                VaultContact(
                    id = existingId,
                    name = cleanName,
                    phone = cleanPhone,
                    note = note.trim()
                )
            )
            _snackbarEvents.tryEmit(if (existingId == 0L) "Contact saved securely" else "Contact updated")
        }
    }

    suspend fun loadDeviceContacts(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        val seen = HashSet<String>()
        val results = mutableListOf<Pair<String, String>>()
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        runCatching {
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val phoneIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                if (nameIdx < 0 || phoneIdx < 0) return@use
                while (cursor.moveToNext()) {
                    val rawName = cursor.getString(nameIdx)?.trim().orEmpty()
                    val rawPhone = cursor.getString(phoneIdx)?.trim().orEmpty()
                    if (rawPhone.isEmpty()) continue
                    val displayName = rawName.ifBlank { rawPhone }
                    val uniqueKey = "$displayName|$rawPhone"
                    if (seen.add(uniqueKey)) {
                        results.add(displayName to rawPhone)
                    }
                }
            }
        }
        results.sortBy { it.first.lowercase() }
        results
    }

    suspend fun resolvePickedContact(uri: Uri): Pair<String, String>? = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        runCatching {
            val contactProjection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME
            )
            var contactId: String? = null
            var displayName = "Unknown"
            resolver.query(uri, contactProjection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idIdx = cursor.getColumnIndex(ContactsContract.Contacts._ID)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    if (idIdx >= 0) contactId = cursor.getString(idIdx)
                    if (nameIdx >= 0) {
                        val rawName = cursor.getString(nameIdx)?.trim()
                        if (!rawName.isNullOrEmpty()) displayName = rawName
                    }
                }
            }
            val id = contactId ?: return@runCatching null
            val phoneProjection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
            var number = ""
            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneProjection,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(id),
                null
            )?.use { phoneCursor ->
                if (phoneCursor.moveToFirst()) {
                    val numIdx = phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    if (numIdx >= 0) {
                        number = phoneCursor.getString(numIdx)?.trim().orEmpty()
                    }
                }
            }
            displayName to number
        }.getOrNull()
    }

    fun importDeviceContacts(selected: List<Pair<String, String>>) {
        if (selected.isEmpty()) return
        viewModelScope.launch {
            selected.forEach { (name, phone) ->
                val cleanPhone = phone.trim()
                if (cleanPhone.isNotEmpty()) {
                    repository.saveContact(
                        VaultContact(
                            name = name.trim().ifBlank { "Imported Contact" },
                            phone = cleanPhone,
                            note = "Imported"
                        )
                    )
                }
            }
            _snackbarEvents.tryEmit(
                if (selected.size == 1) "1 contact imported into vault"
                else "${selected.size} contacts imported into vault"
            )
        }
    }

    fun moveContactToTrash(contact: VaultContact) {
        viewModelScope.launch {
            repository.moveContactToTrash(contact)
            _snackbarEvents.tryEmit("Contact moved to Trash")
        }
    }

    fun restoreContactFromTrash(contact: VaultContact) {
        viewModelScope.launch {
            repository.restoreContactFromTrash(contact)
            _snackbarEvents.tryEmit("Contact restored")
        }
    }

    fun deleteContact(contact: VaultContact) {
        viewModelScope.launch {
            repository.deleteContact(contact.id)
            _snackbarEvents.tryEmit("Contact permanently deleted")
        }
    }

    fun emptyTrashedContacts() {
        viewModelScope.launch {
            repository.emptyTrashedContacts()
            _snackbarEvents.tryEmit("Contacts Trash emptied")
        }
    }

    fun setDisguiseAsCalculator(enabled: Boolean) {
        viewModelScope.launch {
            securityManager.setDisguiseAsCalculator(enabled)
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            securityManager.setAutoLockOnBackground(enabled)
        }
    }

    fun setShakeToLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            securityManager.setShakeToLockEnabled(enabled)
        }
    }

    fun saveDecoyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val saved = securityManager.saveDecoyPin(pin)
            if (saved) {
                _snackbarEvents.tryEmit("Decoy PIN saved")
            } else {
                _snackbarEvents.tryEmit("Decoy PIN must be 4–6 digits and different from real PIN")
            }
            onResult(saved)
        }
    }

    fun clearDecoyPin() {
        viewModelScope.launch {
            securityManager.clearDecoyPin()
            _snackbarEvents.tryEmit("Decoy PIN removed")
        }
    }

    fun saveRecovery(question: String, answer: String) {
        viewModelScope.launch {
            securityManager.saveRecovery(question, answer)
            _snackbarEvents.tryEmit("Recovery question saved")
        }
    }

    fun setPrivacyScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            securityManager.setPrivacyScreenEnabled(enabled)
        }
    }

    fun setIntruderSelfieEnabled(enabled: Boolean) {
        viewModelScope.launch {
            securityManager.setIntruderSelfieEnabled(enabled)
        }
    }

    fun refreshIntruderPhotos() {
        viewModelScope.launch {
            _intruderPhotos.value = withContext(Dispatchers.IO) {
                IntruderSelfieManager.getIntruderPhotos(getApplication())
            }
        }
    }

    fun deleteIntruderPhoto(file: File) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                IntruderSelfieManager.deleteIntruderPhoto(getApplication(), file)
            }
            refreshIntruderPhotos()
            _snackbarEvents.tryEmit(if (deleted) "Intruder photo deleted" else "Could not delete photo")
        }
    }

    fun clearAllIntruderPhotos() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                IntruderSelfieManager.clearAll(getApplication())
            }
            _intruderPhotos.value = emptyList()
            _snackbarEvents.tryEmit("Intruder log cleared")
        }
    }

    fun resetEntireVault(onDone: () -> Unit) {
        viewModelScope.launch {
            repository.clearAllVaultData()
            securityManager.clearPinAndPreferences()
            _privateFiles.value = emptyList()
            _trashedFiles.value = emptyList()
            _intruderPhotos.value = emptyList()
            onDone()
        }
    }
}
