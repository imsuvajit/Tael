package com.imsuvajit.tael.sync

import android.content.Context
import androidx.room.withTransaction
import com.imsuvajit.tael.data.BackupImporter
import com.imsuvajit.tael.data.BudgetEntity
import com.imsuvajit.tael.data.CategoryEntity
import com.imsuvajit.tael.data.IconTypes
import com.imsuvajit.tael.data.LoanDirection
import com.imsuvajit.tael.data.LoanEntity
import com.imsuvajit.tael.data.LoanPaymentEntity
import com.imsuvajit.tael.data.MoneyDatabase
import com.imsuvajit.tael.data.RecurringFrequency
import com.imsuvajit.tael.data.RecurringRuleEntity
import com.imsuvajit.tael.data.TagEntity
import com.imsuvajit.tael.data.TransactionEntity
import com.imsuvajit.tael.data.TransactionTagCrossRef
import com.imsuvajit.tael.data.TransactionTypes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URLEncoder
import java.security.MessageDigest
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

private val cloudOpMutex = Mutex()
private val AMZ_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US)
private val AMZ_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)
private val BACKUP_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)
private const val MAX_REMOTE_PAYLOAD_BYTES = 50L * 1024L * 1024L // 50 MB safety cap

private fun sha256Hex(data: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(data).toHex()

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

private fun isGzipped(bytes: ByteArray): Boolean =
    bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()

private fun gzipBytes(plain: ByteArray): ByteArray {
    val bos = ByteArrayOutputStream((plain.size / 4).coerceAtLeast(64))
    GZIPOutputStream(bos).use { it.write(plain) }
    return bos.toByteArray()
}

private fun readStreamBounded(input: InputStream, maxBytes: Long, label: String): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    var total = 0L
    while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        total += read
        if (total > maxBytes) {
            throw IllegalStateException("$label exceeds safety limit (${maxBytes / (1024L * 1024L)} MB).")
        }
        out.write(buf, 0, read)
    }
    return out.toByteArray()
}

private fun readResponseBytesBounded(resp: Response, label: String): ByteArray {
    val body = resp.body ?: return ByteArray(0)
    val contentLength = body.contentLength()
    if (contentLength > MAX_REMOTE_PAYLOAD_BYTES) {
        throw IllegalStateException("$label exceeds safety limit (${MAX_REMOTE_PAYLOAD_BYTES / (1024L * 1024L)} MB).")
    }
    return body.byteStream().use { readStreamBounded(it, MAX_REMOTE_PAYLOAD_BYTES, label) }
}

private fun gunzipIfNeeded(bytes: ByteArray): ByteArray {
    if (!isGzipped(bytes)) return bytes
    return GZIPInputStream(ByteArrayInputStream(bytes)).use {
        readStreamBounded(it, MAX_REMOTE_PAYLOAD_BYTES, "Decompressed remote payload")
    }
}

private fun sanitizeFlatFilename(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (clean.contains('/') || clean.contains('\\') || clean.contains("..")) return null
    return clean
}

interface RemoteStorageClient {
    suspend fun getBytes(relativePath: String): ByteArray?
    suspend fun putBytes(relativePath: String, bytes: ByteArray, contentType: String)
    suspend fun delete(relativePath: String)
    suspend fun exists(relativePath: String): Boolean
    suspend fun testConnection(): Result<String>
}

data class CloudBackupEntry(
    val filename: String,
    val createdAt: Long,
    val txCount: Int
)

class S3StorageClient(
    endpoint: String,
    bucket: String,
    region: String,
    accessKey: String,
    secretKey: String,
    prefix: String,
    private val http: OkHttpClient
) : RemoteStorageClient {

    private val cleanEndpoint = endpoint.trim().trimEnd('/')
    private val cleanBucket = bucket.trim().trim('/')
    private val cleanRegion = region.trim().ifEmpty { "auto" }
    private val cleanAccessKey = accessKey.trim()
    private val cleanSecretKey = secretKey.trim()
    private val cleanPrefix = prefix.trim().trim('/')

    private fun buildHttpUrl(relativePath: String): HttpUrl {
        val baseParsed = cleanEndpoint.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid S3/R2 endpoint URL: $cleanEndpoint")
        if (cleanBucket.isEmpty()) {
            throw IllegalArgumentException("S3/R2 bucket name is required.")
        }
        val builder = baseParsed.newBuilder().query(null).fragment(null)
        builder.addPathSegment(cleanBucket)
        if (cleanPrefix.isNotEmpty()) {
            cleanPrefix.split('/').filter { it.isNotEmpty() }.forEach { builder.addPathSegment(it) }
        }
        relativePath.trim('/').split('/').filter { it.isNotEmpty() }.forEach { builder.addPathSegment(it) }
        return builder.build()
    }

    private fun executeSigned(
        method: String,
        relativePath: String,
        bodyBytes: ByteArray? = null,
        contentType: String? = null
    ): Response {
        val parsed = buildHttpUrl(relativePath)

        val payload = bodyBytes ?: ByteArray(0)
        val payloadHash = sha256Hex(payload)
        val now = ZonedDateTime.now(ZoneOffset.UTC)
        val amzDate = now.format(AMZ_DATE_FMT)
        val dateStamp = now.format(AMZ_STAMP_FMT)
        val hostHeader = if ((parsed.scheme == "https" && parsed.port == 443) ||
            (parsed.scheme == "http" && parsed.port == 80)
        ) {
            parsed.host
        } else {
            "${parsed.host}:${parsed.port}"
        }

        val canonicalUri = parsed.pathSegments.joinToString("/", prefix = "/") { segment ->
            URLEncoder.encode(segment, "UTF-8")
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~")
        }
        val canonicalHeaders = "host:$hostHeader\nx-amz-content-sha256:$payloadHash\nx-amz-date:$amzDate\n"
        val signedHeaders = "host;x-amz-content-sha256;x-amz-date"
        val canonicalRequest = "$method\n$canonicalUri\n\n$canonicalHeaders\n$signedHeaders\n$payloadHash"

        val scope = "$dateStamp/$cleanRegion/s3/aws4_request"
        val stringToSign = "AWS4-HMAC-SHA256\n$amzDate\n$scope\n${sha256Hex(canonicalRequest.toByteArray(Charsets.UTF_8))}"

        val kDate = hmacSha256("AWS4$cleanSecretKey".toByteArray(Charsets.UTF_8), dateStamp)
        val kRegion = hmacSha256(kDate, cleanRegion)
        val kService = hmacSha256(kRegion, "s3")
        val kSigning = hmacSha256(kService, "aws4_request")
        val signature = hmacSha256(kSigning, stringToSign).toHex()

        val authHeader = "AWS4-HMAC-SHA256 Credential=$cleanAccessKey/$scope, SignedHeaders=$signedHeaders, Signature=$signature"

        val reqBuilder = Request.Builder()
            .url(parsed)
            .header("Host", hostHeader)
            .header("x-amz-date", amzDate)
            .header("x-amz-content-sha256", payloadHash)
            .header("Authorization", authHeader)

        when (method) {
            "GET" -> reqBuilder.get()
            "HEAD" -> reqBuilder.head()
            "DELETE" -> reqBuilder.delete()
            "PUT" -> reqBuilder.put(payload.toRequestBody((contentType ?: "application/octet-stream").toMediaType()))
            else -> throw IllegalArgumentException("Unsupported method: $method")
        }

        return http.newCall(reqBuilder.build()).execute()
    }

    override suspend fun getBytes(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        executeSigned("GET", relativePath).use { resp ->
            when {
                resp.code == 404 -> null
                resp.isSuccessful -> readResponseBytesBounded(resp, "S3 GET $relativePath")
                else -> throw IllegalStateException("S3 GET $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun putBytes(relativePath: String, bytes: ByteArray, contentType: String) = withContext(Dispatchers.IO) {
        executeSigned("PUT", relativePath, bytes, contentType).use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("S3 PUT $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun delete(relativePath: String) = withContext(Dispatchers.IO) {
        executeSigned("DELETE", relativePath).use { resp ->
            if (!resp.isSuccessful && resp.code != 404) {
                throw IllegalStateException("S3 DELETE $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun exists(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        executeSigned("HEAD", relativePath).use { resp ->
            when {
                resp.isSuccessful -> true
                resp.code == 404 -> false
                else -> throw IllegalStateException("S3 HEAD $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val msg = executeSigned("HEAD", "ledger_snapshot.json").use { resp ->
                when {
                    resp.isSuccessful -> "Connected! Existing ledger found in bucket."
                    resp.code == 404 -> "Connected! Bucket is reachable (no ledger uploaded yet)."
                    else -> throw IllegalStateException("HTTP ${resp.code}: check endpoint, bucket, region, and keys.")
                }
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun hmacSha256(key: ByteArray, data: String): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data.toByteArray(Charsets.UTF_8))
    }
}

class WebDavStorageClient(
    baseUrl: String,
    username: String,
    password: String,
    private val http: OkHttpClient
) : RemoteStorageClient {

    private val cleanBaseUrl = baseUrl.trim().trimEnd('/')
    private val authHeader = Credentials.basic(username.trim(), password, Charsets.UTF_8)
    private val ensuredDirs: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun buildHttpUrl(relativePath: String, trailingSlash: Boolean = false): HttpUrl {
        val baseParsed = cleanBaseUrl.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Invalid WebDAV URL: $cleanBaseUrl")
        val builder = baseParsed.newBuilder().query(null).fragment(null)
        relativePath.trim('/').split('/').filter { it.isNotEmpty() }.forEach { builder.addPathSegment(it) }
        if (trailingSlash) {
            builder.addPathSegment("")
        }
        return builder.build()
    }

    private fun ensureParentDir(relativePath: String) {
        val segments = relativePath.trim('/').split('/').filter { it.isNotEmpty() }
        if (segments.size <= 1) return

        val cumulative = StringBuilder()
        for (i in 0 until segments.size - 1) {
            if (i > 0) cumulative.append('/')
            cumulative.append(segments[i])
            val dir = cumulative.toString()
            if (dir in ensuredDirs) continue
            val req = Request.Builder()
                .url(buildHttpUrl(dir, trailingSlash = true))
                .header("Authorization", authHeader)
                .method("MKCOL", null)
                .build()
            val succeeded = runCatching {
                http.newCall(req).execute().use { resp ->
                    resp.isSuccessful || resp.code == 405
                }
            }.getOrDefault(false)
            if (succeeded) {
                ensuredDirs.add(dir)
            }
        }
    }

    override suspend fun getBytes(relativePath: String): ByteArray? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(buildHttpUrl(relativePath))
            .header("Authorization", authHeader)
            .get()
            .build()
        http.newCall(req).execute().use { resp ->
            when {
                resp.code == 404 -> null
                resp.isSuccessful -> readResponseBytesBounded(resp, "WebDAV GET $relativePath")
                else -> throw IllegalStateException("WebDAV GET $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun putBytes(relativePath: String, bytes: ByteArray, contentType: String) = withContext(Dispatchers.IO) {
        ensureParentDir(relativePath)
        val req = Request.Builder()
            .url(buildHttpUrl(relativePath))
            .header("Authorization", authHeader)
            .put(bytes.toRequestBody(contentType.toMediaType()))
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("WebDAV PUT $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun delete(relativePath: String) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(buildHttpUrl(relativePath))
            .header("Authorization", authHeader)
            .delete()
            .build()
        http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code != 404) {
                throw IllegalStateException("WebDAV DELETE $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun exists(relativePath: String): Boolean = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(buildHttpUrl(relativePath))
            .header("Authorization", authHeader)
            .head()
            .build()
        http.newCall(req).execute().use { resp ->
            when {
                resp.isSuccessful -> true
                resp.code == 404 -> false
                else -> throw IllegalStateException("WebDAV HEAD $relativePath failed (HTTP ${resp.code})")
            }
        }
    }

    override suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url(buildHttpUrl("ledger_snapshot.json"))
                .header("Authorization", authHeader)
                .head()
                .build()
            val msg = http.newCall(req).execute().use { resp ->
                when {
                    resp.isSuccessful -> "Connected! Existing WebDAV ledger found."
                    resp.code == 404 -> "Connected! WebDAV folder is reachable."
                    else -> throw IllegalStateException("HTTP ${resp.code}: check WebDAV URL and credentials.")
                }
            }
            Result.success(msg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

object SyncManager {
    private const val MEDIA_CACHE_PREFS = "tael_media_sync_cache"
    private const val KEY_MEDIA_NAMESPACE = "namespace"
    private const val KEY_CONFIRMED_PATHS = "confirmed_paths"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build()
    }

    fun buildClient(config: SyncConfig): RemoteStorageClient? {
        return when (config.provider) {
            SyncProviderType.NONE -> null
            SyncProviderType.S3 -> {
                if (config.s3Endpoint.isBlank() || config.s3Bucket.isBlank() ||
                    config.s3AccessKey.isBlank() || config.s3SecretKey.isBlank()
                ) return null
                S3StorageClient(
                    endpoint = config.s3Endpoint.trim(),
                    bucket = config.s3Bucket.trim(),
                    region = config.s3Region.trim().ifBlank { "auto" },
                    accessKey = config.s3AccessKey.trim(),
                    secretKey = config.s3SecretKey.trim(),
                    prefix = config.s3Prefix.trim(),
                    http = httpClient
                )
            }
            SyncProviderType.WEBDAV -> {
                if (config.webDavUrl.isBlank() || config.webDavUser.isBlank()) return null
                WebDavStorageClient(
                    baseUrl = config.webDavUrl.trim(),
                    username = config.webDavUser.trim(),
                    password = config.webDavPassword,
                    http = httpClient
                )
            }
        }
    }

    internal fun buildTargetId(config: SyncConfig): String {
        val target = when (config.provider) {
            SyncProviderType.S3 -> "s3|${config.s3Endpoint.trim().trimEnd('/')}|${config.s3Bucket.trim()}|${config.s3Prefix.trim().trim('/')}"
            SyncProviderType.WEBDAV -> "webdav|${config.webDavUrl.trim().trimEnd('/')}"
            SyncProviderType.NONE -> "none"
        }
        return sha256Hex(target.toByteArray(Charsets.UTF_8))
    }

    suspend fun testConnection(config: SyncConfig): Result<String> {
        val client = buildClient(config)
            ?: return Result.failure(IllegalArgumentException("Fill in all required sync fields first."))
        return client.testConnection()
    }

    private data class LedgerMergeOutcome(
        val mergedSnapshot: LedgerSnapshot,
        val localChangeCount: Int,
        val hasRemoteDiff: Boolean
    )

    suspend fun syncNow(context: Context): Result<String> = cloudOpMutex.withLock {
        withContext(Dispatchers.IO) {
            val store = SyncConfigStore(context)
            val config = store.loadConfig()
            config.credentialReadError?.let { readErr ->
                store.saveStatus(summary = "Sync failed", error = readErr)
                return@withContext Result.failure(IllegalStateException(readErr))
            }

            val client = buildClient(config)
            if (client == null) {
                val msg = "Cloud sync is not configured."
                store.saveStatus(summary = "Sync failed", error = msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val passphrase = config.encryptionPassphrase
            val encryptEnabled = passphrase.isNotBlank()
            val targetId = buildTargetId(config)
            val requireEncrypted = encryptEnabled && store.isRemoteEncryptionRequired(targetId)

            try {
                val db = MoneyDatabase.getInstance(context)
                val dao = db.moneyDao()

                val remoteBytes = client.getBytes("ledger_snapshot.json")
                val remoteKdfSalt = CloudCrypto.extractKdfSalt(remoteBytes)
                val remoteWasEncrypted = remoteKdfSalt != null
                val kdfSalt = remoteKdfSalt ?: store.getOrCreateVaultSalt()

                val remotePlainBytes = remoteBytes?.let {
                    CloudCrypto.decryptIfNeeded(it, passphrase, requireEncrypted = requireEncrypted)
                }
                val remoteWasGzipped = remotePlainBytes != null && isGzipped(remotePlainBytes)
                val remoteJsonBytes = remotePlainBytes?.let { gunzipIfNeeded(it) }
                val remoteSnap = remoteJsonBytes?.let { parseSnapshot(String(it, Charsets.UTF_8)) } ?: LedgerSnapshot()

                val mergeOutcome = db.withTransaction {
                    val localCategories = dao.getAllCategories()
                    val localTransactions = dao.getAllTransactions()
                    val localTags = dao.getAllTags()
                    val localRefs = dao.getAllTransactionTags()
                    val localBudgets = dao.getAllBudgets()
                    val localRules = dao.getAllRecurringRules()
                    val localLoans = dao.getAllLoans()
                    val localLoanPayments = dao.getAllLoanPayments()

                    val catRes = mergeWithDiff(localCategories, remoteSnap.categories, { it.id }, { it.updatedAt })
                    val txRes = mergeWithDiff(localTransactions, remoteSnap.transactions, { it.id }, { it.updatedAt })
                    val tagRes = mergeWithDiff(localTags, remoteSnap.tags, { it.id }, { it.updatedAt })
                    val refRes = mergeWithDiff(localRefs, remoteSnap.transactionTags, { "${it.transactionId}|${it.tagId}" }, { it.updatedAt })
                    val budgetRes = mergeWithDiff(localBudgets, remoteSnap.budgets, { it.id }, { it.updatedAt })
                    val ruleRes = mergeWithDiff(localRules, remoteSnap.recurringRules, { it.id }, { it.updatedAt })
                    val loanRes = mergeWithDiff(localLoans, remoteSnap.loans, { it.id }, { it.updatedAt })
                    val loanPayRes = mergeWithDiff(localLoanPayments, remoteSnap.loanPayments, { it.id }, { it.updatedAt })

                    val localChangeCount = catRes.toUpsertLocally.size +
                        txRes.toUpsertLocally.size +
                        tagRes.toUpsertLocally.size +
                        refRes.toUpsertLocally.size +
                        budgetRes.toUpsertLocally.size +
                        ruleRes.toUpsertLocally.size +
                        loanRes.toUpsertLocally.size +
                        loanPayRes.toUpsertLocally.size

                    if (localChangeCount > 0) {
                        if (catRes.toUpsertLocally.isNotEmpty()) dao.upsertCategories(catRes.toUpsertLocally)
                        if (txRes.toUpsertLocally.isNotEmpty()) dao.upsertTransactions(txRes.toUpsertLocally)
                        if (tagRes.toUpsertLocally.isNotEmpty()) dao.upsertTags(tagRes.toUpsertLocally)
                        if (refRes.toUpsertLocally.isNotEmpty()) dao.upsertTransactionTags(refRes.toUpsertLocally)
                        if (budgetRes.toUpsertLocally.isNotEmpty()) dao.upsertBudgets(budgetRes.toUpsertLocally)
                        if (ruleRes.toUpsertLocally.isNotEmpty()) dao.upsertRecurringRules(ruleRes.toUpsertLocally)
                        if (loanRes.toUpsertLocally.isNotEmpty()) dao.upsertLoans(loanRes.toUpsertLocally)
                        if (loanPayRes.toUpsertLocally.isNotEmpty()) dao.upsertLoanPayments(loanPayRes.toUpsertLocally)
                    }

                    val hasRemoteDiff = catRes.remoteNeedsUpdate ||
                        txRes.remoteNeedsUpdate ||
                        tagRes.remoteNeedsUpdate ||
                        refRes.remoteNeedsUpdate ||
                        budgetRes.remoteNeedsUpdate ||
                        ruleRes.remoteNeedsUpdate ||
                        loanRes.remoteNeedsUpdate ||
                        loanPayRes.remoteNeedsUpdate

                    LedgerMergeOutcome(
                        mergedSnapshot = LedgerSnapshot(
                            categories = catRes.merged,
                            transactions = txRes.merged,
                            tags = tagRes.merged,
                            transactionTags = refRes.merged,
                            budgets = budgetRes.merged,
                            recurringRules = ruleRes.merged,
                            loans = loanRes.merged,
                            loanPayments = loanPayRes.merged
                        ),
                        localChangeCount = localChangeCount,
                        hasRemoteDiff = hasRemoteDiff
                    )
                }

                val formatUpgradeNeeded = remoteBytes == null ||
                    (remoteWasEncrypted != encryptEnabled) ||
                    !remoteWasGzipped

                val uploadedLedger = mergeOutcome.hasRemoteDiff || formatUpgradeNeeded
                if (uploadedLedger) {
                    val mergedJsonBytes = serializeSnapshot(mergeOutcome.mergedSnapshot).toByteArray(Charsets.UTF_8)
                    val compressedBytes = gzipBytes(mergedJsonBytes)
                    val uploadLedgerBytes = if (encryptEnabled) {
                        CloudCrypto.encrypt(compressedBytes, passphrase, kdfSalt)
                    } else {
                        compressedBytes
                    }
                    client.putBytes("ledger_snapshot.json", uploadLedgerBytes, "application/octet-stream")
                }

                if (encryptEnabled && (remoteWasEncrypted || uploadedLedger)) {
                    store.markRemoteEncryptionRequired(targetId, true)
                } else if (!encryptEnabled && uploadedLedger) {
                    store.markRemoteEncryptionRequired(targetId, false)
                }

                val receiptFiles = mergeOutcome.mergedSnapshot.transactions
                    .asSequence()
                    .filter { !it.isDeleted }
                    .mapNotNull { sanitizeFlatFilename(it.receiptFilename) }
                    .distinct()
                    .toList()

                val iconFiles = mergeOutcome.mergedSnapshot.categories
                    .asSequence()
                    .filter { !it.isDeleted && it.iconType == IconTypes.CUSTOM_IMAGE }
                    .mapNotNull { sanitizeFlatFilename(it.iconValue) }
                    .distinct()
                    .toList()

                val mediaNamespace = buildMediaCacheNamespace(
                    config = config,
                    saltForKey = if (encryptEnabled) kdfSalt else null
                )
                val confirmedMedia = loadConfirmedMedia(
                    context = context,
                    namespace = mediaNamespace,
                    resetCache = remoteBytes == null
                )

                var upReceipts = 0
                var downReceipts = 0
                var upIcons = 0
                var downIcons = 0
                var mediaSyncCompleted = false

                try {
                    val receiptCounts = syncMediaBlobs(
                        client = client,
                        localDir = File(context.filesDir, "receipts").apply { mkdirs() },
                        remoteDir = "receipts",
                        filenames = receiptFiles,
                        passphrase = passphrase,
                        kdfSalt = kdfSalt,
                        confirmedPaths = confirmedMedia
                    )
                    upReceipts = receiptCounts.first
                    downReceipts = receiptCounts.second

                    val iconCounts = syncMediaBlobs(
                        client = client,
                        localDir = File(context.filesDir, "icons").apply { mkdirs() },
                        remoteDir = "icons",
                        filenames = iconFiles,
                        passphrase = passphrase,
                        kdfSalt = kdfSalt,
                        confirmedPaths = confirmedMedia
                    )
                    upIcons = iconCounts.first
                    downIcons = iconCounts.second
                    mediaSyncCompleted = true
                } finally {
                    if (mediaSyncCompleted) {
                        val activePaths = HashSet<String>(receiptFiles.size + iconFiles.size)
                        val suffix = if (encryptEnabled) ".enc" else ""
                        receiptFiles.forEach { activePaths.add("receipts/$it$suffix") }
                        iconFiles.forEach { activePaths.add("icons/$it$suffix") }
                        confirmedMedia.retainAll(activePaths)
                    }
                    saveConfirmedMedia(context, mediaNamespace, confirmedMedia)
                }

                val uploadedBlobs = upReceipts + upIcons
                val downloadedBlobs = downReceipts + downIcons
                val activeTxCount = mergeOutcome.mergedSnapshot.transactions.count { !it.isDeleted }
                val lockTag = if (encryptEnabled) " 🔒" else ""
                val summary = if (mergeOutcome.localChangeCount == 0 && !uploadedLedger && uploadedBlobs == 0 && downloadedBlobs == 0) {
                    "Up to date ($activeTxCount tx)$lockTag"
                } else {
                    "Synced $activeTxCount tx (↑$uploadedBlobs ↓$downloadedBlobs media)$lockTag"
                }
                store.saveStatus(summary = summary, error = null)
                Result.success(summary)
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                store.saveStatus(summary = "Sync failed", error = err.message ?: "Unknown error")
                Result.failure(err)
            }
        }
    }

    private fun buildMediaCacheNamespace(config: SyncConfig, saltForKey: ByteArray?): String {
        val encTag = if (saltForKey != null) "enc:${saltForKey.toHex()}" else "plain"
        val target = when (config.provider) {
            SyncProviderType.S3 -> "s3|${config.s3Endpoint.trim().trimEnd('/')}|${config.s3Bucket.trim()}|${config.s3Prefix.trim().trim('/')}"
            SyncProviderType.WEBDAV -> "webdav|${config.webDavUrl.trim().trimEnd('/')}"
            SyncProviderType.NONE -> "none"
        }
        return sha256Hex("$target|$encTag".toByteArray(Charsets.UTF_8))
    }

    private fun loadConfirmedMedia(
        context: Context,
        namespace: String,
        resetCache: Boolean
    ): MutableSet<String> {
        if (resetCache) return HashSet()
        val prefs = context.getSharedPreferences(MEDIA_CACHE_PREFS, Context.MODE_PRIVATE)
        val savedNs = prefs.getString(KEY_MEDIA_NAMESPACE, null)
        if (savedNs != namespace) return HashSet()
        val savedSet = prefs.getStringSet(KEY_CONFIRMED_PATHS, null) ?: return HashSet()
        return HashSet(savedSet)
    }

    private fun saveConfirmedMedia(
        context: Context,
        namespace: String,
        confirmedPaths: Set<String>
    ) {
        val prefs = context.getSharedPreferences(MEDIA_CACHE_PREFS, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_MEDIA_NAMESPACE, namespace)
            .putStringSet(KEY_CONFIRMED_PATHS, HashSet(confirmedPaths))
            .apply()
    }

    private suspend fun syncMediaBlobs(
        client: RemoteStorageClient,
        localDir: File,
        remoteDir: String,
        filenames: List<String>,
        passphrase: String,
        kdfSalt: ByteArray,
        confirmedPaths: MutableSet<String>
    ): Pair<Int, Int> {
        val encryptEnabled = passphrase.isNotBlank()
        var uploaded = 0
        var downloaded = 0

        filenames.forEach { filename ->
            val localFile = safeChildFile(localDir, filename) ?: return@forEach
            val legacyPath = "$remoteDir/$filename"
            val encPath = "$remoteDir/$filename.enc"
            val activeRemotePath = if (encryptEnabled) encPath else legacyPath

            if (localFile.exists() && localFile.length() == 0L) {
                runCatching { localFile.delete() }
            }

            if (localFile.exists()) {
                if (activeRemotePath in confirmedPaths) {
                    return@forEach
                }
                if (encryptEnabled) {
                    if (client.exists(encPath)) {
                        confirmedPaths.add(encPath)
                    } else {
                        val encBytes = CloudCrypto.encrypt(localFile.readBytes(), passphrase, kdfSalt)
                        client.putBytes(encPath, encBytes, "application/octet-stream")
                        uploaded++
                        confirmedPaths.add(encPath)
                        runCatching { client.delete(legacyPath) }
                    }
                } else {
                    if (client.exists(legacyPath)) {
                        confirmedPaths.add(legacyPath)
                        runCatching { client.delete(encPath) }
                    } else {
                        client.putBytes(legacyPath, localFile.readBytes(), "image/webp")
                        uploaded++
                        confirmedPaths.add(legacyPath)
                        runCatching { client.delete(encPath) }
                    }
                }
            } else if (encryptEnabled) {
                val encBytes = client.getBytes(encPath)
                if (encBytes != null) {
                    val plain = CloudCrypto.decryptIfNeeded(encBytes, passphrase, requireEncrypted = true)
                    writeBytesAtomic(localFile, plain)
                    downloaded++
                    confirmedPaths.add(encPath)
                } else {
                    val legacyBytes = client.getBytes(legacyPath)
                    if (legacyBytes != null) {
                        val plain = CloudCrypto.decryptIfNeeded(legacyBytes, passphrase)
                        writeBytesAtomic(localFile, plain)
                        downloaded++
                        val upgradedOk = runCatching {
                            val upgraded = CloudCrypto.encrypt(plain, passphrase, kdfSalt)
                            client.putBytes(encPath, upgraded, "application/octet-stream")
                            client.delete(legacyPath)
                        }.isSuccess
                        if (upgradedOk) confirmedPaths.add(encPath)
                    }
                }
            } else {
                val legacyBytes = client.getBytes(legacyPath)
                if (legacyBytes != null) {
                    val plain = CloudCrypto.decryptIfNeeded(legacyBytes, passphrase)
                    writeBytesAtomic(localFile, plain)
                    downloaded++
                    confirmedPaths.add(legacyPath)
                } else {
                    val encBytes = client.getBytes(encPath)
                    if (encBytes != null) {
                        val plain = CloudCrypto.decryptIfNeeded(encBytes, passphrase, requireEncrypted = true)
                        writeBytesAtomic(localFile, plain)
                        downloaded++
                    }
                }
            }
        }
        return uploaded to downloaded
    }

    private fun safeChildFile(parentDir: File, filename: String): File? {
        val clean = sanitizeFlatFilename(filename) ?: return null
        val parentCanonical = parentDir.canonicalPath
        val candidate = File(parentDir, clean)
        val candidateCanonical = candidate.canonicalPath
        return if (candidateCanonical.startsWith(parentCanonical + File.separator)) candidate else null
    }

    private fun writeBytesAtomic(target: File, bytes: ByteArray) {
        val parent = target.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmpFile = File(parent, "${target.name}.${System.nanoTime()}.tmp")
        try {
            FileOutputStream(tmpFile).use { out ->
                out.write(bytes)
                out.flush()
                runCatching { out.fd.sync() }
            }
            if (!tmpFile.renameTo(target)) {
                if (target.exists()) target.delete()
                if (!tmpFile.renameTo(target)) {
                    FileOutputStream(target).use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    tmpFile.delete()
                }
            }
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        }
    }

    internal data class MergeResult<T>(
        val merged: List<T>,
        val toUpsertLocally: List<T>,
        val remoteNeedsUpdate: Boolean
    )

    internal fun <T> mergeWithDiff(
        local: List<T>,
        remote: List<T>,
        keySelector: (T) -> String,
        updatedAtSelector: (T) -> Long
    ): MergeResult<T> {
        val localMap = LinkedHashMap<String, T>(local.size)
        local.forEach { item ->
            val key = keySelector(item)
            val existing = localMap[key]
            if (existing == null || updatedAtSelector(item) >= updatedAtSelector(existing)) {
                localMap[key] = item
            }
        }

        val remoteMap = LinkedHashMap<String, T>(remote.size)
        remote.forEach { item ->
            val key = keySelector(item)
            val existing = remoteMap[key]
            if (existing == null || updatedAtSelector(item) >= updatedAtSelector(existing)) {
                remoteMap[key] = item
            }
        }

        val mergedMap = LinkedHashMap<String, T>(localMap)
        val toUpsertLocally = mutableListOf<T>()

        for ((key, remoteItem) in remoteMap) {
            val localItem = localMap[key]
            if (localItem == null || updatedAtSelector(remoteItem) > updatedAtSelector(localItem)) {
                mergedMap[key] = remoteItem
                toUpsertLocally.add(remoteItem)
            }
        }

        var remoteNeedsUpdate = false
        for ((key, mergedItem) in mergedMap) {
            val remoteItem = remoteMap[key]
            if (remoteItem == null || mergedItem != remoteItem) {
                remoteNeedsUpdate = true
                break
            }
        }

        return MergeResult(
            merged = mergedMap.values.toList(),
            toUpsertLocally = toUpsertLocally,
            remoteNeedsUpdate = remoteNeedsUpdate
        )
    }

    private data class LedgerSnapshot(
        val categories: List<CategoryEntity> = emptyList(),
        val transactions: List<TransactionEntity> = emptyList(),
        val tags: List<TagEntity> = emptyList(),
        val transactionTags: List<TransactionTagCrossRef> = emptyList(),
        val budgets: List<BudgetEntity> = emptyList(),
        val recurringRules: List<RecurringRuleEntity> = emptyList(),
        val loans: List<LoanEntity> = emptyList(),
        val loanPayments: List<LoanPaymentEntity> = emptyList()
    )

    private fun serializeSnapshot(snap: LedgerSnapshot): String {
        val root = JSONObject()
        root.put("schemaVersion", 4)
        root.put("exportedAt", System.currentTimeMillis())

        val catArr = JSONArray()
        snap.categories.forEach { c ->
            catArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("parentId", c.parentId ?: JSONObject.NULL)
                put("iconType", c.iconType)
                put("iconValue", c.iconValue)
                put("colorArgb", c.colorArgb ?: JSONObject.NULL)
                put("sortOrder", c.sortOrder)
                put("updatedAt", c.updatedAt)
                put("isDeleted", c.isDeleted)
            })
        }
        root.put("categories", catArr)

        val txArr = JSONArray()
        snap.transactions.forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id)
                put("amountMinor", t.amountMinor)
                put("type", t.type)
                put("categoryId", t.categoryId)
                put("note", t.note ?: JSONObject.NULL)
                put("receiptFilename", t.receiptFilename ?: JSONObject.NULL)
                put("timestamp", t.timestamp)
                put("updatedAt", t.updatedAt)
                put("isDeleted", t.isDeleted)
            })
        }
        root.put("transactions", txArr)

        val tagArr = JSONArray()
        snap.tags.forEach { g ->
            tagArr.put(JSONObject().apply {
                put("id", g.id)
                put("name", g.name)
                put("updatedAt", g.updatedAt)
                put("isDeleted", g.isDeleted)
            })
        }
        root.put("tags", tagArr)

        val refArr = JSONArray()
        snap.transactionTags.forEach { r ->
            refArr.put(JSONObject().apply {
                put("transactionId", r.transactionId)
                put("tagId", r.tagId)
                put("updatedAt", r.updatedAt)
                put("isDeleted", r.isDeleted)
            })
        }
        root.put("transactionTags", refArr)

        val budgetArr = JSONArray()
        snap.budgets.forEach { b ->
            budgetArr.put(JSONObject().apply {
                put("id", b.id)
                put("categoryId", b.categoryId ?: JSONObject.NULL)
                put("limitMinor", b.limitMinor)
                put("updatedAt", b.updatedAt)
                put("isDeleted", b.isDeleted)
            })
        }
        root.put("budgets", budgetArr)

        val recArr = JSONArray()
        snap.recurringRules.forEach { r ->
            recArr.put(JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("amountMinor", r.amountMinor)
                put("type", r.type)
                put("categoryId", r.categoryId)
                put("note", r.note ?: JSONObject.NULL)
                put("frequency", r.frequency)
                put("nextDueDate", r.nextDueDate)
                put("autoPost", r.autoPost)
                put("updatedAt", r.updatedAt)
                put("isDeleted", r.isDeleted)
            })
        }
        root.put("recurringRules", recArr)

        val loanArr = JSONArray()
        snap.loans.forEach { l ->
            loanArr.put(JSONObject().apply {
                put("id", l.id)
                put("personName", l.personName)
                put("direction", l.direction)
                put("principalMinor", l.principalMinor)
                put("timestamp", l.timestamp)
                put("dueDate", l.dueDate ?: JSONObject.NULL)
                put("note", l.note ?: JSONObject.NULL)
                put("updatedAt", l.updatedAt)
                put("isDeleted", l.isDeleted)
            })
        }
        root.put("loans", loanArr)

        val loanPayArr = JSONArray()
        snap.loanPayments.forEach { p ->
            loanPayArr.put(JSONObject().apply {
                put("id", p.id)
                put("loanId", p.loanId)
                put("amountMinor", p.amountMinor)
                put("timestamp", p.timestamp)
                put("note", p.note ?: JSONObject.NULL)
                put("updatedAt", p.updatedAt)
                put("isDeleted", p.isDeleted)
            })
        }
        root.put("loanPayments", loanPayArr)

        return root.toString()
    }

    private fun JSONObject.optNullableString(key: String): String? =
        if (isNull(key)) null else optString(key, "").takeIf { it.isNotEmpty() }

    private fun parseSnapshot(json: String): LedgerSnapshot {
        val root = JSONObject(json)

        val categories = mutableListOf<CategoryEntity>()
        val catArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catArr.length()) {
            val o = catArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val name = o.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            val rawIconType = o.optString("iconType", IconTypes.EMOJI)
            val rawIconValue = o.optString("iconValue", "💰")
            val safeIconType: String
            val safeIconValue: String
            if (rawIconType == IconTypes.CUSTOM_IMAGE) {
                val cleanIcon = sanitizeFlatFilename(rawIconValue)
                if (cleanIcon != null) {
                    safeIconType = IconTypes.CUSTOM_IMAGE
                    safeIconValue = cleanIcon
                } else {
                    safeIconType = IconTypes.EMOJI
                    safeIconValue = "💰"
                }
            } else {
                safeIconType = rawIconType
                safeIconValue = rawIconValue.ifBlank { "💰" }
            }
            val rawParentId = o.optNullableString("parentId")?.takeIf { it != id }
            categories.add(
                CategoryEntity(
                    id = id,
                    name = name,
                    parentId = rawParentId,
                    iconType = safeIconType,
                    iconValue = safeIconValue,
                    colorArgb = if (o.isNull("colorArgb")) null else o.optLong("colorArgb"),
                    sortOrder = o.optInt("sortOrder", i),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val transactions = mutableListOf<TransactionEntity>()
        val txArr = root.optJSONArray("transactions") ?: JSONArray()
        for (i in 0 until txArr.length()) {
            val o = txArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            val rawType = o.optString("type", TransactionTypes.EXPENSE)
            val safeType = if (rawType == TransactionTypes.INCOME) {
                TransactionTypes.INCOME
            } else {
                TransactionTypes.EXPENSE
            }
            transactions.add(
                TransactionEntity(
                    id = id,
                    amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L),
                    type = safeType,
                    categoryId = o.optString("categoryId", ""),
                    note = o.optNullableString("note"),
                    receiptFilename = sanitizeFlatFilename(o.optNullableString("receiptFilename")),
                    timestamp = o.optLong("timestamp", 0L),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val tags = mutableListOf<TagEntity>()
        val tagArr = root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagArr.length()) {
            val o = tagArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val name = o.optString("name", "").trim()
            if (id.isEmpty() || name.isEmpty()) continue
            tags.add(
                TagEntity(
                    id = id,
                    name = name,
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val refs = mutableListOf<TransactionTagCrossRef>()
        val refArr = root.optJSONArray("transactionTags") ?: JSONArray()
        for (i in 0 until refArr.length()) {
            val o = refArr.optJSONObject(i) ?: continue
            val txId = o.optString("transactionId", "").trim()
            val tagId = o.optString("tagId", "").trim()
            if (txId.isEmpty() || tagId.isEmpty()) continue
            refs.add(
                TransactionTagCrossRef(
                    transactionId = txId,
                    tagId = tagId,
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val budgets = mutableListOf<BudgetEntity>()
        val budgetArr = root.optJSONArray("budgets") ?: JSONArray()
        for (i in 0 until budgetArr.length()) {
            val o = budgetArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            budgets.add(
                BudgetEntity(
                    id = id,
                    categoryId = o.optNullableString("categoryId"),
                    limitMinor = o.optLong("limitMinor", 0L).coerceAtLeast(0L),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val rules = mutableListOf<RecurringRuleEntity>()
        val recArr = root.optJSONArray("recurringRules") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val title = o.optString("title", "").trim()
            if (id.isEmpty() || title.isEmpty()) continue
            val rawType = o.optString("type", TransactionTypes.EXPENSE)
            val safeType = if (rawType == TransactionTypes.INCOME) {
                TransactionTypes.INCOME
            } else {
                TransactionTypes.EXPENSE
            }
            val rawFreq = o.optString("frequency", RecurringFrequency.MONTHLY)
            val safeFreq = when (rawFreq) {
                RecurringFrequency.WEEKLY, RecurringFrequency.MONTHLY, RecurringFrequency.YEARLY -> rawFreq
                else -> RecurringFrequency.MONTHLY
            }
            rules.add(
                RecurringRuleEntity(
                    id = id,
                    title = title,
                    amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L),
                    type = safeType,
                    categoryId = o.optString("categoryId", ""),
                    note = o.optNullableString("note"),
                    frequency = safeFreq,
                    nextDueDate = o.optLong("nextDueDate", 0L),
                    autoPost = o.optBoolean("autoPost", false),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val loans = mutableListOf<LoanEntity>()
        val loanArr = root.optJSONArray("loans") ?: JSONArray()
        for (i in 0 until loanArr.length()) {
            val o = loanArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val personName = o.optString("personName", "").trim()
            if (id.isEmpty() || personName.isEmpty()) continue
            val rawDir = o.optString("direction", LoanDirection.LENT)
            val safeDir = if (rawDir == LoanDirection.BORROWED) {
                LoanDirection.BORROWED
            } else {
                LoanDirection.LENT
            }
            loans.add(
                LoanEntity(
                    id = id,
                    personName = personName,
                    direction = safeDir,
                    principalMinor = o.optLong("principalMinor", 0L).coerceAtLeast(0L),
                    timestamp = o.optLong("timestamp", 0L),
                    dueDate = if (o.isNull("dueDate")) null else o.optLong("dueDate"),
                    note = o.optNullableString("note"),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        val loanPayments = mutableListOf<LoanPaymentEntity>()
        val loanPayArr = root.optJSONArray("loanPayments") ?: JSONArray()
        for (i in 0 until loanPayArr.length()) {
            val o = loanPayArr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            val loanId = o.optString("loanId", "").trim()
            if (id.isEmpty() || loanId.isEmpty()) continue
            loanPayments.add(
                LoanPaymentEntity(
                    id = id,
                    loanId = loanId,
                    amountMinor = o.optLong("amountMinor", 0L).coerceAtLeast(0L),
                    timestamp = o.optLong("timestamp", 0L),
                    note = o.optNullableString("note"),
                    updatedAt = o.optLong("updatedAt", 0L),
                    isDeleted = o.optBoolean("isDeleted", false)
                )
            )
        }

        return LedgerSnapshot(categories, transactions, tags, refs, budgets, rules, loans, loanPayments)
    }
}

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
