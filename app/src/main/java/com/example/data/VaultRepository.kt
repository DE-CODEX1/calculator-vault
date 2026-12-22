package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.URLUtil
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.UUID

class VaultRepository(
    private val context: Context,
    private val dao: VaultDao
) {
    private val photosDir: File by lazy {
        File(context.filesDir, "vault_photos").apply {
            if (!exists()) mkdirs()
        }
    }

    private val videosDir: File by lazy {
        File(context.filesDir, "vault_videos").apply {
            if (!exists()) mkdirs()
        }
    }

    private val trashDir: File by lazy {
        File(context.filesDir, "vault_trash").apply {
            if (!exists()) mkdirs()
        }
    }

    private val privateFilesDir: File by lazy {
        File(context.filesDir, "vault_files").apply {
            if (!exists()) mkdirs()
        }
    }

    private val audioDir: File by lazy {
        File(context.filesDir, "vault_audio").apply {
            if (!exists()) mkdirs()
        }
    }

    val notes: Flow<List<VaultNote>> = dao.observeNotes()
    val photos: Flow<List<VaultPhoto>> = dao.observePhotos()
    val secrets: Flow<List<VaultSecret>> = dao.observeSecrets()
    val contacts: Flow<List<VaultContact>> = dao.observeContacts()

    suspend fun saveNote(note: VaultNote) {
        if (note.id == 0L) {
            dao.insertNote(note.copy(updatedAt = System.currentTimeMillis()))
        } else {
            dao.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteNote(id: Long) = dao.deleteNoteById(id)

    suspend fun saveSecret(secret: VaultSecret) {
        if (secret.id == 0L) {
            dao.insertSecret(secret.copy(updatedAt = System.currentTimeMillis()))
        } else {
            dao.updateSecret(secret.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteSecret(id: Long) = dao.deleteSecretById(id)

    suspend fun saveContact(contact: VaultContact) {
        if (contact.id == 0L) {
            dao.insertContact(contact.copy(updatedAt = System.currentTimeMillis()))
        } else {
            dao.updateContact(contact.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteContact(id: Long) = dao.deleteContactById(id)

    suspend fun moveContactToTrash(contact: VaultContact) {
        dao.updateContact(contact.copy(isTrashed = true, trashedAt = System.currentTimeMillis()))
    }

    suspend fun restoreContactFromTrash(contact: VaultContact) {
        dao.updateContact(contact.copy(isTrashed = false, trashedAt = null))
    }

    suspend fun emptyTrashedContacts() = dao.emptyTrashedContacts()

    suspend fun importMedia(uri: Uri): Result<VaultPhoto> = withContext(Dispatchers.IO) {
        runCatching {
            val resolvedMime = context.contentResolver.getType(uri)
                ?.lowercase()
                ?.trim()
                ?: "image/jpeg"
            val isVideo = resolvedMime.startsWith("video/")
            val mediaType = if (isVideo) VaultPhoto.TYPE_VIDEO else VaultPhoto.TYPE_PHOTO
            val safeExt = safeExtensionForMime(resolvedMime, isVideo)
            val prefix = if (isVideo) "vv" else "vp"
            val safeName = "${prefix}_${UUID.randomUUID()}.$safeExt"
            val baseDir = if (isVideo) videosDir else photosDir

            val targetFile = resolveSafeMediaFile(baseDir, safeName)
                ?: throw SecurityException("Invalid vault media path.")

            val originalTitle = queryDisplayName(uri)
                ?.substringBeforeLast('.')
                ?.take(48)
                ?.ifBlank { null }
                ?: if (isVideo) "Private Video" else "Private Photo"

            val inputStream = context.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Could not open selected media.")

            var totalBytes = 0L
            inputStream.use { input ->
                FileOutputStream(targetFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        totalBytes += read
                    }
                    output.flush()
                }
            }

            if (totalBytes <= 0L) {
                targetFile.delete()
                throw IllegalStateException("Selected media file is empty.")
            }

            val item = VaultPhoto(
                title = originalTitle,
                fileName = safeName,
                addedAt = System.currentTimeMillis(),
                sizeBytes = totalBytes,
                mediaType = mediaType,
                mimeType = resolvedMime,
                isTrashed = false,
                trashedAt = null
            )
            val id = dao.insertPhoto(item)
            item.copy(id = id)
        }
    }

    suspend fun downloadToVault(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimetype: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val safeUserAgent = userAgent
                ?.replace(Regex("[\\r\\n\\t]"), " ")
                ?.take(256)
                ?.trim()

            var currentUrl = validatePublicHttpUrl(url)
                ?: throw SecurityException("Blocked unsafe download URL.")

            var connection: HttpURLConnection? = null
            var redirects = 0
            try {
                while (true) {
                    val conn = (URL(currentUrl).openConnection() as? HttpURLConnection)
                        ?: throw IllegalStateException("Unsupported download connection.")
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = 15_000
                    conn.readTimeout = 30_000
                    if (!safeUserAgent.isNullOrBlank()) {
                        conn.setRequestProperty("User-Agent", safeUserAgent)
                    }
                    conn.connect()

                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location")
                        conn.disconnect()
                        if (location.isNullOrBlank() || redirects >= 5) {
                            throw IllegalStateException("Too many redirects.")
                        }
                        val resolved = URL(URL(currentUrl), location).toString()
                        currentUrl = validatePublicHttpUrl(resolved)
                            ?: throw SecurityException("Blocked unsafe redirect URL.")
                        redirects++
                        continue
                    }
                    if (code !in 200..299) {
                        conn.disconnect()
                        throw IllegalStateException("Download returned HTTP $code.")
                    }
                    connection = conn
                    break
                }

                val effectiveMime = (mimetype?.takeIf { it.isNotBlank() }
                    ?: connection?.contentType?.substringBefore(';'))
                    ?.lowercase()
                    ?.trim()
                    ?: "application/octet-stream"

                val isVideo = effectiveMime.startsWith("video/")
                val isImage = effectiveMime.startsWith("image/")
                val isAudio = effectiveMime.startsWith("audio/")
                val baseDir = when {
                    isVideo -> videosDir
                    isImage -> photosDir
                    isAudio -> audioDir
                    else -> privateFilesDir
                }
                val ext = when {
                    isVideo -> safeExtensionForMime(effectiveMime, isVideo = true)
                    isImage -> safeExtensionForMime(effectiveMime, isVideo = false)
                    else -> safeFileExtensionForMime(effectiveMime)
                }
                val prefix = when {
                    isVideo -> "vv_dl"
                    isImage -> "vp_dl"
                    isAudio -> "va_dl"
                    else -> "vf_dl"
                }
                val safeName = "${prefix}_${UUID.randomUUID()}.$ext"
                val targetFile = resolveSafeMediaFile(baseDir, safeName)
                    ?: throw SecurityException("Invalid vault download path.")

                val maxBytes = 100L * 1024L * 1024L
                var totalBytes = 0L
                val input = connection!!.getInputStream()
                try {
                    input.use { stream ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = stream.read(buffer)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > maxBytes) {
                                    throw IllegalStateException("File exceeds 100 MB safety limit.")
                                }
                                output.write(buffer, 0, read)
                            }
                            output.flush()
                        }
                    }
                } catch (e: Exception) {
                    targetFile.delete()
                    throw e
                }

                if (totalBytes <= 0L) {
                    targetFile.delete()
                    throw IllegalStateException("Downloaded file is empty.")
                }

                val guessedName = runCatching {
                    URLUtil.guessFileName(currentUrl, contentDisposition, effectiveMime)
                }.getOrNull()
                    ?.substringBeforeLast('.')
                    ?.replace(Regex("[^a-zA-Z0-9 _-]"), "")
                    ?.trim()
                    ?.take(48)
                    ?.ifBlank { null }

                if (isImage || isVideo) {
                    val item = VaultPhoto(
                        title = guessedName ?: if (isVideo) "Downloaded Video" else "Downloaded Photo",
                        fileName = safeName,
                        addedAt = System.currentTimeMillis(),
                        sizeBytes = totalBytes,
                        mediaType = if (isVideo) VaultPhoto.TYPE_VIDEO else VaultPhoto.TYPE_PHOTO,
                        mimeType = effectiveMime,
                        isTrashed = false,
                        trashedAt = null
                    )
                    dao.insertPhoto(item)
                    if (isVideo) "Video saved to Vault Media" else "Photo saved to Vault Media"
                } else if (isAudio) {
                    "Audio saved to Voice Notes Vault"
                } else {
                    "File saved privately in Vault"
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun validatePublicHttpUrl(rawUrl: String): String? {
        val parsed = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.trim().orEmpty()
        if (host.isEmpty()) return null
        val isAllowedHost = runCatching {
            val addresses = InetAddress.getAllByName(host)
            addresses.isNotEmpty() && addresses.none { addr ->
                addr.isLoopbackAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isAnyLocalAddress ||
                    addr.isMulticastAddress
            }
        }.getOrDefault(false)
        return if (isAllowedHost) rawUrl.trim() else null
    }

    private fun safeFileExtensionForMime(mime: String): String {
        return when (mime) {
            "application/pdf" -> "pdf"
            "text/plain" -> "txt"
            "application/zip" -> "zip"
            "audio/mpeg" -> "mp3"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
            "audio/aac" -> "aac"
            "audio/wav", "audio/x-wav" -> "wav"
            "audio/ogg" -> "ogg"
            else -> "bin"
        }
    }

    fun getMediaFile(item: VaultPhoto): File? {
        val baseDir = when {
            item.isTrashed -> trashDir
            item.isVideo -> videosDir
            else -> photosDir
        }
        return resolveSafeMediaFile(baseDir, item.fileName)?.takeIf { it.exists() }
    }

    fun getShareUri(item: VaultPhoto): Uri? {
        if (item.isTrashed) return null
        val file = getMediaFile(item) ?: return null
        val authority = "${context.packageName}.fileprovider"
        return runCatching {
            FileProvider.getUriForFile(context, authority, file)
        }.getOrNull()
    }

    fun listPrivateFiles(): List<File> {
        return runCatching {
            privateFilesDir.listFiles()
                ?.filter { it.isFile && resolveSafeMediaFile(privateFilesDir, it.name) != null }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun getPrivateFileShareUri(file: File): Uri? {
        val safeFile = resolveSafeMediaFile(privateFilesDir, file.name)?.takeIf { it.exists() } ?: return null
        val authority = "${context.packageName}.fileprovider"
        return runCatching {
            FileProvider.getUriForFile(context, authority, safeFile)
        }.getOrNull()
    }

    fun getMimeTypeForFile(file: File): String {
        return when (file.extension.lowercase()) {
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            "zip" -> "application/zip"
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            else -> "application/octet-stream"
        }
    }

    suspend fun movePrivateFileToTrash(file: File): Boolean = withContext(Dispatchers.IO) {
        val sourceFile = resolveSafeMediaFile(privateFilesDir, file.name)?.takeIf { it.exists() }
            ?: return@withContext false
        val trashFile = resolveSafeMediaFile(trashDir, file.name) ?: return@withContext false
        if (sourceFile.renameTo(trashFile)) {
            true
        } else {
            runCatching {
                sourceFile.copyTo(trashFile, overwrite = true)
                sourceFile.delete()
            }.getOrDefault(false)
        }
    }

    suspend fun listTrashedPrivateFiles(): List<File> = withContext(Dispatchers.IO) {
        val trackedNames = dao.getAllPhotosOnce().mapTo(HashSet()) { it.fileName }
        runCatching {
            trashDir.listFiles()
                ?.filter {
                    it.isFile &&
                        it.name !in trackedNames &&
                        resolveSafeMediaFile(trashDir, it.name) != null
                }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun moveAudioToTrash(file: File): Boolean = withContext(Dispatchers.IO) {
        val sourceFile = resolveSafeMediaFile(audioDir, file.name)?.takeIf { it.exists() }
            ?: return@withContext false
        val trashFile = resolveSafeMediaFile(trashDir, file.name) ?: return@withContext false
        if (sourceFile.renameTo(trashFile)) {
            true
        } else {
            runCatching {
                sourceFile.copyTo(trashFile, overwrite = true)
                sourceFile.delete()
            }.getOrDefault(false)
        }
    }

    fun listAudioFiles(): List<File> {
        return runCatching {
            audioDir.listFiles()
                ?.filter { it.isFile && resolveSafeMediaFile(audioDir, it.name) != null }
                ?.sortedByDescending { it.lastModified() }
                ?: emptyList()
        }.getOrDefault(emptyList())
    }

    suspend fun restorePrivateFileFromTrash(file: File): Boolean = withContext(Dispatchers.IO) {
        val trashFile = resolveSafeMediaFile(trashDir, file.name)?.takeIf { it.exists() }
            ?: return@withContext false
        val ext = trashFile.extension.lowercase()
        val isVideo = ext in setOf("mp4", "webm", "mkv", "mov", "3gp")
        val isImage = ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif")
        val isAudio = ext in setOf("m4a", "mp3", "aac", "wav", "ogg")
        val targetDir = when {
            isVideo -> videosDir
            isImage -> photosDir
            isAudio -> audioDir
            else -> privateFilesDir
        }
        val targetFile = resolveSafeMediaFile(targetDir, trashFile.name) ?: return@withContext false
        val moved = if (trashFile.renameTo(targetFile)) {
            true
        } else {
            runCatching {
                trashFile.copyTo(targetFile, overwrite = true)
                trashFile.delete()
            }.getOrDefault(false)
        }
        if (moved && (isVideo || isImage)) {
            val alreadyTracked = dao.getAllPhotosOnce().any { it.fileName == targetFile.name }
            if (!alreadyTracked) {
                dao.insertPhoto(
                    VaultPhoto(
                        title = targetFile.nameWithoutExtension.take(48).ifBlank {
                            if (isVideo) "Restored Video" else "Restored Photo"
                        },
                        fileName = targetFile.name,
                        addedAt = System.currentTimeMillis(),
                        sizeBytes = targetFile.length(),
                        mediaType = if (isVideo) VaultPhoto.TYPE_VIDEO else VaultPhoto.TYPE_PHOTO,
                        mimeType = getMimeTypeForFile(targetFile),
                        isTrashed = false,
                        trashedAt = null
                    )
                )
            }
        }
        moved
    }

    suspend fun deleteTrashedPrivateFile(file: File): Boolean = withContext(Dispatchers.IO) {
        val safeFile = resolveSafeMediaFile(trashDir, file.name) ?: return@withContext false
        if (safeFile.exists()) safeFile.delete() else false
    }

    suspend fun moveToTrash(item: VaultPhoto) = withContext(Dispatchers.IO) {
        val sourceDir = if (item.isVideo) videosDir else photosDir
        val sourceFile = resolveSafeMediaFile(sourceDir, item.fileName)
        val trashFile = resolveSafeMediaFile(trashDir, item.fileName)
        if (sourceFile != null && trashFile != null && sourceFile.exists()) {
            sourceFile.renameTo(trashFile)
        }
        dao.updatePhoto(item.copy(isTrashed = true, trashedAt = System.currentTimeMillis()))
    }

    suspend fun restoreFromTrash(item: VaultPhoto) = withContext(Dispatchers.IO) {
        val targetDir = if (item.isVideo) videosDir else photosDir
        val trashFile = resolveSafeMediaFile(trashDir, item.fileName)
        val targetFile = resolveSafeMediaFile(targetDir, item.fileName)
        if (trashFile != null && targetFile != null && trashFile.exists()) {
            trashFile.renameTo(targetFile)
        }
        dao.updatePhoto(item.copy(isTrashed = false, trashedAt = null))
    }

    suspend fun deletePhotoPermanently(photo: VaultPhoto) = withContext(Dispatchers.IO) {
        val dirs = listOf(trashDir, if (photo.isVideo) videosDir else photosDir)
        dirs.forEach { dir ->
            resolveSafeMediaFile(dir, photo.fileName)?.takeIf { it.exists() }?.delete()
        }
        dao.deletePhotoById(photo.id)
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val trashed = dao.getAllPhotosOnce().filter { it.isTrashed }
        trashed.forEach { item ->
            resolveSafeMediaFile(trashDir, item.fileName)?.takeIf { it.exists() }?.delete()
            dao.deletePhotoById(item.id)
        }
        trashDir.listFiles()?.forEach { file ->
            resolveSafeMediaFile(trashDir, file.name)?.delete()
        }
    }

    suspend fun clearAllVaultData() = withContext(Dispatchers.IO) {
        val allMedia = dao.getAllPhotosOnce()
        allMedia.forEach { item ->
            listOf(photosDir, videosDir, trashDir).forEach { dir ->
                resolveSafeMediaFile(dir, item.fileName)?.takeIf { it.exists() }?.delete()
            }
        }
        listOf(photosDir, videosDir, trashDir, privateFilesDir, audioDir).forEach { dir ->
            dir.listFiles()?.forEach { file ->
                resolveSafeMediaFile(dir, file.name)?.delete()
            }
        }
        IntruderSelfieManager.clearAll(context)
        dao.clearNotes()
        dao.clearPhotos()
        dao.clearSecrets()
        dao.clearContacts()
    }

    private fun resolveSafeMediaFile(baseDir: File, fileName: String): File? {
        if (fileName.isBlank() || fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) {
            return null
        }
        val base = baseDir.canonicalFile
        val target = File(base, fileName).canonicalFile
        return if (target.path.startsWith(base.path + File.separator)) target else null
    }

    private fun safeExtensionForMime(mime: String, isVideo: Boolean): String {
        return when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic" -> "heic"
            "image/heif" -> "heif"
            "image/jpeg", "image/jpg" -> "jpg"
            "video/webm" -> "webm"
            "video/x-matroska" -> "mkv"
            "video/quicktime" -> "mov"
            "video/3gpp" -> "3gp"
            "video/mp4" -> "mp4"
            else -> if (isVideo) "mp4" else "jpg"
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}
