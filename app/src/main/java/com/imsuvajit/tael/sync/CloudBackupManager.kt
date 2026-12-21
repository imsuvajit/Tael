package com.imsuvajit.tael.sync

import android.content.Context
import com.imsuvajit.tael.data.BackupImporter
import com.imsuvajit.tael.data.MoneyDatabase
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val BACKUP_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)

data class CloudBackupEntry(
    val filename: String,
    val createdAt: Long,
    val txCount: Int
)

object CloudBackupManager {
    private const val MAX_BACKUPS = 5
    private const val INDEX_PATH = "backups/index.json"

    private fun isSafeBackupPath(path: String): Boolean {
        if (!path.startsWith("backups/")) return false
        val leaf = path.removePrefix("backups/")
        return sanitizeFlatFilename(leaf) != null
    }

    suspend fun createCloudBackup(context: Context): Result<String> = cloudOpMutex.withLock {
        withContext(Dispatchers.IO) {
            val store = SyncConfigStore(context)
            val config = store.loadConfig()
            config.credentialReadError?.let { readErr ->
                store.saveBackupStatus(summary = "Cloud backup failed", error = readErr)
                return@withContext Result.failure(IllegalStateException(readErr))
            }

            val client = SyncManager.buildClient(config)
            if (client == null) {
                val msg = "Configure S3/R2 or WebDAV first."
                store.saveBackupStatus(summary = "Cloud backup failed", error = msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val passphrase = config.encryptionPassphrase
            val encryptEnabled = passphrase.isNotBlank()
            val targetId = SyncManager.buildTargetId(config)
            val requireEncrypted = encryptEnabled && store.isRemoteEncryptionRequired(targetId)

            try {
                val rawIndexBytes = client.getBytes(INDEX_PATH)
                val kdfSalt = CloudCrypto.extractKdfSalt(rawIndexBytes) ?: store.getOrCreateVaultSalt()
                val existing = parseIndexBytes(rawIndexBytes, passphrase, requireEncrypted = requireEncrypted)

                val now = System.currentTimeMillis()
                val stamp = ZonedDateTime.now(ZoneOffset.UTC).format(BACKUP_STAMP_FMT)
                var path = "backups/backup_$stamp.json"
                if (existing.any { it.filename == path }) {
                    path = "backups/backup_${stamp}_${now % 1000L}.json"
                }

                val plainJsonBytes = BackupImporter.exportJson(context).toByteArray(Charsets.UTF_8)
                val txCount = MoneyDatabase.getInstance(context).moneyDao().countActiveTransactions()

                val uploadBytes = if (encryptEnabled) {
                    CloudCrypto.encrypt(plainJsonBytes, passphrase, kdfSalt)
                } else {
                    plainJsonBytes
                }
                val contentType = if (encryptEnabled) "application/octet-stream" else "application/json"
                client.putBytes(path, uploadBytes, contentType)

                val updated = (listOf(CloudBackupEntry(path, now, txCount)) + existing)
                    .distinctBy { it.filename }
                    .sortedByDescending { it.createdAt }

                val kept = updated.take(MAX_BACKUPS)
                val pruned = updated.drop(MAX_BACKUPS)

                saveIndex(client, kept, passphrase, kdfSalt)

                if (encryptEnabled) {
                    store.markRemoteEncryptionRequired(targetId, true)
                }

                var deletedCount = 0
                pruned.forEach { old ->
                    if (isSafeBackupPath(old.filename) && runCatching { client.delete(old.filename) }.isSuccess) {
                        deletedCount++
                    }
                }

                val lockTag = if (encryptEnabled) " 🔒" else ""
                val summary = if (deletedCount > 0) {
                    "Backup saved (${kept.size}/$MAX_BACKUPS kept, $deletedCount old pruned)$lockTag"
                } else {
                    "Backup saved (${kept.size}/$MAX_BACKUPS stored)$lockTag"
                }
                store.saveBackupStatus(summary = summary, error = null)
                Result.success(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                store.saveBackupStatus(summary = "Cloud backup failed", error = err.message ?: "Unknown error")
                Result.failure(err)
            }
        }
    }

    suspend fun listCloudBackups(context: Context): Result<List<CloudBackupEntry>> = withContext(Dispatchers.IO) {
        val store = SyncConfigStore(context)
        val config = store.loadConfig()
        config.credentialReadError?.let { readErr ->
            return@withContext Result.failure(IllegalStateException(readErr))
        }

        val client = SyncManager.buildClient(config)
            ?: return@withContext Result.failure(IllegalStateException("Configure S3/R2 or WebDAV first."))

        val targetId = SyncManager.buildTargetId(config)
        val requireEncrypted = config.encryptionPassphrase.isNotBlank() && store.isRemoteEncryptionRequired(targetId)

        try {
            val rawIndexBytes = client.getBytes(INDEX_PATH)
            Result.success(parseIndexBytes(rawIndexBytes, config.encryptionPassphrase, requireEncrypted = requireEncrypted))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreCloudBackup(context: Context, entry: CloudBackupEntry): Result<String> = cloudOpMutex.withLock {
        withContext(Dispatchers.IO) {
            val store = SyncConfigStore(context)
            val config = store.loadConfig()
            config.credentialReadError?.let { readErr ->
                return@withContext Result.failure(IllegalStateException(readErr))
            }

            val client = SyncManager.buildClient(config)
                ?: return@withContext Result.failure(IllegalStateException("Configure S3/R2 or WebDAV first."))

            val targetId = SyncManager.buildTargetId(config)
            val requireEncrypted = config.encryptionPassphrase.isNotBlank() && store.isRemoteEncryptionRequired(targetId)

            try {
                if (!isSafeBackupPath(entry.filename)) {
                    throw IllegalStateException("Invalid cloud backup path.")
                }
                val bytes = client.getBytes(entry.filename)
                    ?: throw IllegalStateException("Backup file was not found in cloud storage.")
                val plainBytes = gunzipIfNeeded(
                    CloudCrypto.decryptIfNeeded(
                        bytes,
                        config.encryptionPassphrase,
                        requireEncrypted = requireEncrypted
                    )
                )
                val msg = BackupImporter.importJson(
                    context = context,
                    jsonText = String(plainBytes, Charsets.UTF_8),
                    replaceExisting = true
                ).getOrThrow()
                Result.success(msg)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun parseIndexBytes(
        rawBytes: ByteArray?,
        passphrase: String,
        requireEncrypted: Boolean = false
    ): List<CloudBackupEntry> {
        if (rawBytes == null) return emptyList()
        val plainBytes = gunzipIfNeeded(
            CloudCrypto.decryptIfNeeded(rawBytes, passphrase, requireEncrypted = requireEncrypted)
        )
        val root = JSONObject(String(plainBytes, Charsets.UTF_8))
        val arr = root.optJSONArray("backups") ?: JSONArray()
        val out = mutableListOf<CloudBackupEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val filename = o.optString("filename", "").trim()
            if (!isSafeBackupPath(filename)) continue
            out.add(
                CloudBackupEntry(
                    filename = filename,
                    createdAt = o.optLong("createdAt", 0L),
                    txCount = o.optInt("txCount", 0)
                )
            )
        }
        return out.sortedByDescending { it.createdAt }
    }

    private suspend fun saveIndex(
        client: RemoteStorageClient,
        entries: List<CloudBackupEntry>,
        passphrase: String,
        kdfSalt: ByteArray
    ) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("filename", e.filename)
                put("createdAt", e.createdAt)
                put("txCount", e.txCount)
            })
        }
        val root = JSONObject().apply {
            put("maxBackups", MAX_BACKUPS)
            put("backups", arr)
        }
        val plainBytes = root.toString().toByteArray(Charsets.UTF_8)
        val encryptEnabled = passphrase.isNotBlank()
        val payload = if (encryptEnabled) {
            CloudCrypto.encrypt(plainBytes, passphrase, kdfSalt)
        } else {
            plainBytes
        }
        val contentType = if (encryptEnabled) "application/octet-stream" else "application/json"
        client.putBytes(INDEX_PATH, payload, contentType)
    }
}
