package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

    // Notes
    @Query("SELECT * FROM vault_notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeNotes(): Flow<List<VaultNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: VaultNote): Long

    @Update
    suspend fun updateNote(note: VaultNote)

    @Query("DELETE FROM vault_notes WHERE id = :id")
    suspend fun deleteNoteById(id: Long)

    // Photos & Videos (Active + Trash)
    @Query("SELECT * FROM vault_photos ORDER BY addedAt DESC")
    fun observePhotos(): Flow<List<VaultPhoto>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: VaultPhoto): Long

    @Update
    suspend fun updatePhoto(photo: VaultPhoto)

    @Query("DELETE FROM vault_photos WHERE id = :id")
    suspend fun deletePhotoById(id: Long)

    @Query("SELECT * FROM vault_photos")
    suspend fun getAllPhotosOnce(): List<VaultPhoto>

    // Secrets
    @Query("SELECT * FROM vault_secrets ORDER BY updatedAt DESC")
    fun observeSecrets(): Flow<List<VaultSecret>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSecret(secret: VaultSecret): Long

    @Update
    suspend fun updateSecret(secret: VaultSecret)

    @Query("DELETE FROM vault_secrets WHERE id = :id")
    suspend fun deleteSecretById(id: Long)

    // Contacts
    @Query("SELECT * FROM vault_contacts ORDER BY name COLLATE NOCASE ASC")
    fun observeContacts(): Flow<List<VaultContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: VaultContact): Long

    @Update
    suspend fun updateContact(contact: VaultContact)

    @Query("DELETE FROM vault_contacts WHERE id = :id")
    suspend fun deleteContactById(id: Long)

    @Query("DELETE FROM vault_contacts WHERE isTrashed = 1")
    suspend fun emptyTrashedContacts()

    // Reset
    @Query("DELETE FROM vault_notes")
    suspend fun clearNotes()

    @Query("DELETE FROM vault_photos")
    suspend fun clearPhotos()

    @Query("DELETE FROM vault_secrets")
    suspend fun clearSecrets()

    @Query("DELETE FROM vault_contacts")
    suspend fun clearContacts()
}
