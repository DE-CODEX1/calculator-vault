package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_notes")
data class VaultNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String = "Personal",
    val pinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_photos")
data class VaultPhoto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val addedAt: Long = System.currentTimeMillis(),
    val sizeBytes: Long = 0L,
    val mediaType: String = TYPE_PHOTO,
    val mimeType: String = "image/jpeg",
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null
) {
    val isVideo: Boolean get() = mediaType == TYPE_VIDEO

    companion object {
        const val TYPE_PHOTO = "PHOTO"
        const val TYPE_VIDEO = "VIDEO"
    }
}

@Entity(tableName = "vault_secrets")
data class VaultSecret(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val username: String,
    val password: String,
    val note: String = "",
    val category: String = "Login",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_contacts")
data class VaultContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null
)
