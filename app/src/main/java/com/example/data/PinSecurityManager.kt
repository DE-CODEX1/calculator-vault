package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

private val Context.vaultPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "calcvault_security_prefs"
)

data class VaultSecuritySettings(
    val isPinSet: Boolean = false,
    val pinLength: Int = 4,
    val hasDecoyPin: Boolean = false,
    val decoyPinLength: Int = 0,
    val recoveryQuestion: String? = null,
    val hasRecoveryConfigured: Boolean = false,
    val disguiseAsCalculator: Boolean = true,
    val autoLockOnBackground: Boolean = true,
    val shakeToLockEnabled: Boolean = true,
    val privacyScreenEnabled: Boolean = false,
    val intruderSelfieEnabled: Boolean = false,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L,
    val accountDisplayName: String? = null,
    val accountEmail: String? = null,
    val hasSeenLoginPrompt: Boolean = false
)

class PinSecurityManager(private val context: Context) {

    private companion object {
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        val KEY_PIN_SALT = stringPreferencesKey("pin_salt")
        val KEY_PIN_LENGTH = intPreferencesKey("pin_length")
        val KEY_DECOY_HASH = stringPreferencesKey("decoy_pin_hash")
        val KEY_DECOY_SALT = stringPreferencesKey("decoy_pin_salt")
        val KEY_DECOY_LENGTH = intPreferencesKey("decoy_pin_length")
        val KEY_SEC_QUESTION = stringPreferencesKey("sec_question")
        val KEY_SEC_ANSWER_HASH = stringPreferencesKey("sec_answer_hash")
        val KEY_SEC_ANSWER_SALT = stringPreferencesKey("sec_answer_salt")
        val KEY_DISGUISE_CALCULATOR = booleanPreferencesKey("disguise_calculator")
        val KEY_AUTO_LOCK = booleanPreferencesKey("auto_lock_on_background")
        val KEY_SHAKE_TO_LOCK = booleanPreferencesKey("shake_to_lock_enabled")
        val KEY_PRIVACY_SCREEN = booleanPreferencesKey("privacy_screen_enabled")
        val KEY_INTRUDER_SELFIE = booleanPreferencesKey("intruder_selfie_enabled")
        val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        val KEY_LOCKOUT_UNTIL = longPreferencesKey("lockout_until_millis")
        val KEY_ACCOUNT_NAME_ENC = stringPreferencesKey("account_name_enc")
        val KEY_ACCOUNT_EMAIL_ENC = stringPreferencesKey("account_email_enc")
        val KEY_HAS_SEEN_LOGIN_PROMPT = booleanPreferencesKey("has_seen_login_prompt")

        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val ACCOUNT_KEY_ALIAS = "calcvault_account_cache_key"
        const val GCM_TAG_BITS = 128
        const val GCM_IV_BYTES = 12

        const val PBKDF2_ITERATIONS = 120_000
        const val KEY_BIT_LENGTH = 256
        const val MAX_FAILED_BEFORE_LOCKOUT = 5
        const val LOCKOUT_DURATION_MS = 15_000L
    }

    val settingsFlow: Flow<VaultSecuritySettings> = context.vaultPrefsDataStore.data.map { prefs ->
        val hash = prefs[KEY_PIN_HASH]
        val salt = prefs[KEY_PIN_SALT]
        val decoyHash = prefs[KEY_DECOY_HASH]
        val decoySalt = prefs[KEY_DECOY_SALT]
        val q = prefs[KEY_SEC_QUESTION]
        val aHash = prefs[KEY_SEC_ANSWER_HASH]
        val aSalt = prefs[KEY_SEC_ANSWER_SALT]
        VaultSecuritySettings(
            isPinSet = !hash.isNullOrBlank() && !salt.isNullOrBlank(),
            pinLength = prefs[KEY_PIN_LENGTH] ?: 4,
            hasDecoyPin = !decoyHash.isNullOrBlank() && !decoySalt.isNullOrBlank(),
            decoyPinLength = prefs[KEY_DECOY_LENGTH] ?: 0,
            recoveryQuestion = q?.takeIf { it.isNotBlank() },
            hasRecoveryConfigured = !q.isNullOrBlank() && !aHash.isNullOrBlank() && !aSalt.isNullOrBlank(),
            disguiseAsCalculator = prefs[KEY_DISGUISE_CALCULATOR] ?: true,
            autoLockOnBackground = prefs[KEY_AUTO_LOCK] ?: true,
            shakeToLockEnabled = prefs[KEY_SHAKE_TO_LOCK] ?: true,
            privacyScreenEnabled = prefs[KEY_PRIVACY_SCREEN] ?: false,
            intruderSelfieEnabled = prefs[KEY_INTRUDER_SELFIE] ?: false,
            failedAttempts = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
            lockoutUntilMillis = prefs[KEY_LOCKOUT_UNTIL] ?: 0L,
            accountDisplayName = prefs[KEY_ACCOUNT_NAME_ENC]?.let(::decryptWithKeystore),
            accountEmail = prefs[KEY_ACCOUNT_EMAIL_ENC]?.let(::decryptWithKeystore),
            hasSeenLoginPrompt = prefs[KEY_HAS_SEEN_LOGIN_PROMPT] ?: false
        )
    }

    suspend fun getSettings(): VaultSecuritySettings = settingsFlow.first()

    suspend fun savePin(pin: String) {
        require(pin.length in 4..6 && pin.all { it.isDigit() }) {
            "PIN must be 4 to 6 digits."
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(pin, salt)
        context.vaultPrefsDataStore.edit { prefs ->
            prefs[KEY_PIN_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[KEY_PIN_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
            prefs[KEY_PIN_LENGTH] = pin.length
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKOUT_UNTIL] = 0L
        }
    }

    /**
     * Saves a salted PBKDF2-SHA256 decoy PIN that opens an empty vault.
     * Returns false if the decoy PIN matches the real PIN.
     */
    suspend fun saveDecoyPin(decoyPin: String): Boolean {
        if (decoyPin.length !in 4..6 || !decoyPin.all { it.isDigit() }) return false
        val prefs = context.vaultPrefsDataStore.data.first()
        if (matchesStoredHash(decoyPin, prefs[KEY_PIN_SALT], prefs[KEY_PIN_HASH])) {
            return false
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(decoyPin, salt)
        context.vaultPrefsDataStore.edit { editPrefs ->
            editPrefs[KEY_DECOY_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            editPrefs[KEY_DECOY_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
            editPrefs[KEY_DECOY_LENGTH] = decoyPin.length
        }
        return true
    }

    suspend fun clearDecoyPin() {
        context.vaultPrefsDataStore.edit { prefs ->
            prefs.remove(KEY_DECOY_SALT)
            prefs.remove(KEY_DECOY_HASH)
            prefs.remove(KEY_DECOY_LENGTH)
        }
    }

    suspend fun saveRecovery(question: String, answer: String) {
        val cleanQ = question.trim()
        val normalizedA = answer.trim().lowercase()
        if (cleanQ.isEmpty() || normalizedA.isEmpty()) return
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(normalizedA, salt)
        context.vaultPrefsDataStore.edit { prefs ->
            prefs[KEY_SEC_QUESTION] = cleanQ
            prefs[KEY_SEC_ANSWER_SALT] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[KEY_SEC_ANSWER_HASH] = Base64.encodeToString(hash, Base64.NO_WRAP)
        }
    }

    suspend fun verifyRecoveryAnswer(inputAnswer: String): Boolean {
        val prefs = context.vaultPrefsDataStore.data.first()
        val normalized = inputAnswer.trim().lowercase()
        if (normalized.isEmpty()) return false
        val ok = matchesStoredHash(normalized, prefs[KEY_SEC_ANSWER_SALT], prefs[KEY_SEC_ANSWER_HASH])
        if (ok) {
            // Clear PIN & lockout so user can immediately choose a new PIN without wiping vault data
            context.vaultPrefsDataStore.edit { editPrefs ->
                editPrefs.remove(KEY_PIN_HASH)
                editPrefs.remove(KEY_PIN_SALT)
                editPrefs[KEY_FAILED_ATTEMPTS] = 0
                editPrefs[KEY_LOCKOUT_UNTIL] = 0L
            }
        }
        return ok
    }

    suspend fun verifyPin(input: String): VerifyResult {
        val prefs = context.vaultPrefsDataStore.data.first()
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs[KEY_LOCKOUT_UNTIL] ?: 0L
        if (lockoutUntil > now) {
            return VerifyResult.LockedOut(((lockoutUntil - now) + 999L) / 1000L)
        }

        val saltEncoded = prefs[KEY_PIN_SALT] ?: return VerifyResult.NotConfigured
        val hashEncoded = prefs[KEY_PIN_HASH] ?: return VerifyResult.NotConfigured

        if (matchesStoredHash(input, saltEncoded, hashEncoded)) {
            context.vaultPrefsDataStore.edit { editPrefs ->
                editPrefs[KEY_FAILED_ATTEMPTS] = 0
                editPrefs[KEY_LOCKOUT_UNTIL] = 0L
            }
            return VerifyResult.Success
        }

        if (matchesStoredHash(input, prefs[KEY_DECOY_SALT], prefs[KEY_DECOY_HASH])) {
            context.vaultPrefsDataStore.edit { editPrefs ->
                editPrefs[KEY_FAILED_ATTEMPTS] = 0
                editPrefs[KEY_LOCKOUT_UNTIL] = 0L
            }
            return VerifyResult.DecoySuccess
        }

        val attempts = (prefs[KEY_FAILED_ATTEMPTS] ?: 0) + 1
        return if (attempts >= MAX_FAILED_BEFORE_LOCKOUT) {
            val until = now + LOCKOUT_DURATION_MS
            context.vaultPrefsDataStore.edit { editPrefs ->
                editPrefs[KEY_FAILED_ATTEMPTS] = 0
                editPrefs[KEY_LOCKOUT_UNTIL] = until
            }
            VerifyResult.LockedOut(LOCKOUT_DURATION_MS / 1000L)
        } else {
            context.vaultPrefsDataStore.edit { editPrefs ->
                editPrefs[KEY_FAILED_ATTEMPTS] = attempts
            }
            VerifyResult.Invalid(attemptsRemaining = MAX_FAILED_BEFORE_LOCKOUT - attempts)
        }
    }

    suspend fun setDisguiseAsCalculator(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_DISGUISE_CALCULATOR] = enabled }
    }

    suspend fun setAutoLockOnBackground(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_AUTO_LOCK] = enabled }
    }

    suspend fun setShakeToLockEnabled(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_SHAKE_TO_LOCK] = enabled }
    }

    suspend fun setPrivacyScreenEnabled(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_PRIVACY_SCREEN] = enabled }
    }

    suspend fun setIntruderSelfieEnabled(enabled: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_INTRUDER_SELFIE] = enabled }
    }

    suspend fun saveAccountCache(name: String, email: String) {
        val cleanName = name.trim().take(80)
        val cleanEmail = email.trim().take(160)
        context.vaultPrefsDataStore.edit { prefs ->
            if (cleanName.isNotEmpty()) {
                encryptWithKeystore(cleanName)?.let { prefs[KEY_ACCOUNT_NAME_ENC] = it }
            } else {
                prefs.remove(KEY_ACCOUNT_NAME_ENC)
            }
            if (cleanEmail.isNotEmpty()) {
                encryptWithKeystore(cleanEmail)?.let { prefs[KEY_ACCOUNT_EMAIL_ENC] = it }
            } else {
                prefs.remove(KEY_ACCOUNT_EMAIL_ENC)
            }
        }
    }

    suspend fun clearAccountCache() {
        context.vaultPrefsDataStore.edit { prefs ->
            prefs.remove(KEY_ACCOUNT_NAME_ENC)
            prefs.remove(KEY_ACCOUNT_EMAIL_ENC)
        }
    }

    suspend fun setHasSeenLoginPrompt(seen: Boolean) {
        context.vaultPrefsDataStore.edit { it[KEY_HAS_SEEN_LOGIN_PROMPT] = seen }
    }

    suspend fun clearPinAndPreferences() {
        context.vaultPrefsDataStore.edit { it.clear() }
    }

    private fun getOrCreateAccountKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(ACCOUNT_KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        keyGenerator.init(
            KeyGenParameterSpec.Builder(
                ACCOUNT_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGenerator.generateKey()
    }

    private fun encryptWithKeystore(plainText: String): String? {
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAccountKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + cipherBytes.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(cipherBytes, 0, combined, iv.size, cipherBytes.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun decryptWithKeystore(encoded: String): String? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val cipherBytes = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAccountKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun matchesStoredHash(candidate: String, saltEncoded: String?, hashEncoded: String?): Boolean {
        if (saltEncoded.isNullOrBlank() || hashEncoded.isNullOrBlank()) return false
        val salt = Base64.decode(saltEncoded, Base64.NO_WRAP)
        val expectedHash = Base64.decode(hashEncoded, Base64.NO_WRAP)
        val candidateHash = deriveHash(candidate, salt)
        return MessageDigest.isEqual(expectedHash, candidateHash)
    }

    private fun deriveHash(secret: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BIT_LENGTH)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    sealed interface VerifyResult {
        data object Success : VerifyResult
        data object DecoySuccess : VerifyResult
        data object NotConfigured : VerifyResult
        data class Invalid(val attemptsRemaining: Int) : VerifyResult
        data class LockedOut(val secondsRemaining: Long) : VerifyResult
    }
}
