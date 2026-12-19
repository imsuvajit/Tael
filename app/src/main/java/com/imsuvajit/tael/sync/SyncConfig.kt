package com.imsuvajit.tael.sync

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class SyncProviderType(val label: String) {
    NONE("Off"),
    S3("S3 / R2"),
    WEBDAV("WebDAV")
}

enum class CloudBackupSchedule(val label: String) {
    OFF("Off"),
    DAILY("Daily"),
    WEEKLY("Weekly")
}

data class SyncConfig(
    val provider: SyncProviderType = SyncProviderType.NONE,
    val s3Endpoint: String = "",
    val s3Bucket: String = "",
    val s3Region: String = "auto",
    val s3AccessKey: String = "",
    val s3SecretKey: String = "",
    val s3Prefix: String = "tael",
    val webDavUrl: String = "",
    val webDavUser: String = "",
    val webDavPassword: String = "",
    val encryptionPassphrase: String = "",
    val autoSyncEnabled: Boolean = false,
    val syncIntervalHours: Long = 6L,
    val syncOnLaunch: Boolean = false,
    val syncAfterSave: Boolean = false,
    val cloudBackupSchedule: CloudBackupSchedule = CloudBackupSchedule.OFF,
    val credentialReadError: String? = null
)

data class SyncStatusInfo(
    val lastSyncTimeMillis: Long = 0L,
    val lastSummary: String = "Never synced",
    val lastError: String? = null,
    val lastBackupTimeMillis: Long = 0L,
    val lastBackupSummary: String = "No cloud backups yet",
    val lastBackupError: String? = null
)

class SyncConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("money_sync_prefs", Context.MODE_PRIVATE)

    fun loadConfig(): SyncConfig {
        val providerName = prefs.getString("provider", SyncProviderType.NONE.name) ?: SyncProviderType.NONE.name
        val provider = runCatching { SyncProviderType.valueOf(providerName) }.getOrDefault(SyncProviderType.NONE)
        val backupName = prefs.getString("cloud_backup_schedule", CloudBackupSchedule.OFF.name) ?: CloudBackupSchedule.OFF.name
        val backupSchedule = runCatching { CloudBackupSchedule.valueOf(backupName) }.getOrDefault(CloudBackupSchedule.OFF)

        val decryptErrors = mutableListOf<String>()
        val s3Secret = decryptField("s3_secret_key_enc", "S3 Secret Key", decryptErrors)
        val webDavPass = decryptField("webdav_pass_enc", "WebDAV Password", decryptErrors)
        val encPassphrase = decryptField("sync_encryption_pass_enc", "Encryption Passphrase", decryptErrors)

        val readError = if (decryptErrors.isNotEmpty()) {
            "Could not decrypt saved ${decryptErrors.joinToString(", ")} from Android Keystore. Retry or re-enter credentials in Cloud Sync settings."
        } else {
            null
        }

        return SyncConfig(
            provider = provider,
            s3Endpoint = prefs.getString("s3_endpoint", "") ?: "",
            s3Bucket = prefs.getString("s3_bucket", "") ?: "",
            s3Region = prefs.getString("s3_region", "auto") ?: "auto",
            s3AccessKey = prefs.getString("s3_access_key", "") ?: "",
            s3SecretKey = s3Secret,
            s3Prefix = prefs.getString("s3_prefix", "tael") ?: "tael",
            webDavUrl = prefs.getString("webdav_url", "") ?: "",
            webDavUser = prefs.getString("webdav_user", "") ?: "",
            webDavPassword = webDavPass,
            encryptionPassphrase = encPassphrase,
            autoSyncEnabled = prefs.getBoolean("auto_sync", false),
            syncIntervalHours = prefs.getLong("sync_interval_hours", 6L).coerceIn(1L, 24L),
            syncOnLaunch = prefs.getBoolean("sync_on_launch", false),
            syncAfterSave = prefs.getBoolean("sync_after_save", false),
            cloudBackupSchedule = backupSchedule,
            credentialReadError = readError
        )
    }

    fun saveConfig(config: SyncConfig): Result<Unit> = runCatching {
        // Encrypt all secrets first so a Keystore error aborts before mutating SharedPreferences.
        val encS3Secret = encryptOrThrow(config.s3SecretKey.trim())
        val encWebDavPass = encryptOrThrow(config.webDavPassword)
        val encPassphrase = encryptOrThrow(config.encryptionPassphrase)

        val editor = prefs.edit()
            .putString("provider", config.provider.name)
            .putString("s3_endpoint", config.s3Endpoint.trim())
            .putString("s3_bucket", config.s3Bucket.trim())
            .putString("s3_region", config.s3Region.trim().ifEmpty { "auto" })
            .putString("s3_access_key", config.s3AccessKey.trim())
            .putString("s3_secret_key_enc", encS3Secret)
            .putString("s3_prefix", config.s3Prefix.trim().trim('/'))
            .putString("webdav_url", config.webDavUrl.trim())
            .putString("webdav_user", config.webDavUser.trim())
            .putString("webdav_pass_enc", encWebDavPass)
            .putString("sync_encryption_pass_enc", encPassphrase)
            .putBoolean("auto_sync", config.autoSyncEnabled)
            .putLong("sync_interval_hours", config.syncIntervalHours.coerceIn(1L, 24L))
            .putBoolean("sync_on_launch", config.syncOnLaunch)
            .putBoolean("sync_after_save", config.syncAfterSave)
            .putString("cloud_backup_schedule", config.cloudBackupSchedule.name)

        if (config.encryptionPassphrase.isBlank()) {
            editor.remove(KEY_ENCRYPTED_TARGET_ID)
        }
        editor.apply()
    }

    fun isRemoteEncryptionRequired(targetId: String): Boolean {
        return prefs.getString(KEY_ENCRYPTED_TARGET_ID, null) == targetId
    }

    fun markRemoteEncryptionRequired(targetId: String, required: Boolean) {
        if (required) {
            prefs.edit().putString(KEY_ENCRYPTED_TARGET_ID, targetId).apply()
        } else {
            prefs.edit().remove(KEY_ENCRYPTED_TARGET_ID).apply()
        }
    }

    fun getOrCreateVaultSalt(): ByteArray {
        synchronized(KEYSTORE_LOCK) {
            val existing = prefs.getString("sync_vault_salt", null)
            if (!existing.isNullOrBlank()) {
                val decoded = runCatching { Base64.decode(existing, Base64.NO_WRAP) }.getOrNull()
                if (decoded != null && decoded.size == 16) return decoded
                Log.w(TAG, "Corrupted sync_vault_salt detected (decoded length=${decoded?.size}); regenerating a new 16-byte salt.")
            }
            val created = ByteArray(16).also { SecureRandom().nextBytes(it) }
            prefs.edit().putString("sync_vault_salt", Base64.encodeToString(created, Base64.NO_WRAP)).apply()
            return created
        }
    }

    fun loadStatus(): SyncStatusInfo {
        return SyncStatusInfo(
            lastSyncTimeMillis = prefs.getLong("last_sync_time", 0L),
            lastSummary = prefs.getString("last_sync_summary", "Never synced") ?: "Never synced",
            lastError = prefs.getString("last_sync_error", null),
            lastBackupTimeMillis = prefs.getLong("last_backup_time", 0L),
            lastBackupSummary = prefs.getString("last_backup_summary", "No cloud backups yet") ?: "No cloud backups yet",
            lastBackupError = prefs.getString("last_backup_error", null)
        )
    }

    fun saveStatus(summary: String, error: String?) {
        prefs.edit()
            .putLong("last_sync_time", System.currentTimeMillis())
            .putString("last_sync_summary", summary)
            .putString("last_sync_error", error)
            .apply()
    }

    fun saveBackupStatus(summary: String, error: String?) {
        prefs.edit()
            .putLong("last_backup_time", System.currentTimeMillis())
            .putString("last_backup_summary", summary)
            .putString("last_backup_error", error)
            .apply()
    }

    private fun getExistingKeyOrNull(): SecretKey? = synchronized(KEYSTORE_LOCK) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun getOrCreateKey(): SecretKey = synchronized(KEYSTORE_LOCK) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@synchronized existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        generator.generateKey()
    }

    private fun encryptOrThrow(plain: String): String {
        if (plain.isEmpty()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            throw IllegalStateException("Android Keystore encryption failed; previous credentials were preserved.", e)
        }
    }

    private fun decryptField(prefKey: String, label: String, errors: MutableList<String>): String {
        val encoded = prefs.getString(prefKey, "") ?: ""
        if (encoded.isEmpty()) return ""
        val plain = decryptOrNull(encoded)
        if (plain == null) {
            errors.add(label)
            return ""
        }
        return plain
    }

    private fun decryptOrNull(encoded: String): String? {
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size < 12 + 16) return null
            val iv = combined.copyOfRange(0, 12)
            val ciphertext = combined.copyOfRange(12, combined.size)
            val key = getExistingKeyOrNull() ?: return@runCatching null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        private const val TAG = "SyncConfigStore"
        private const val KEY_ALIAS = "tael_sync_aes"
        private const val KEY_ENCRYPTED_TARGET_ID = "sync_encrypted_target_id"
        private val KEYSTORE_LOCK = Any()
    }
}
