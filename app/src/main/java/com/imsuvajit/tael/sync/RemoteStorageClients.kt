package com.imsuvajit.tael.sync

import java.net.URLEncoder
import java.security.MessageDigest
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

private val AMZ_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US)
private val AMZ_STAMP_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)

private fun sha256Hex(data: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(data).toHex()

private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

interface RemoteStorageClient {
    suspend fun getBytes(relativePath: String): ByteArray?
    suspend fun putBytes(relativePath: String, bytes: ByteArray, contentType: String)
    suspend fun delete(relativePath: String)
    suspend fun exists(relativePath: String): Boolean
    suspend fun testConnection(): Result<String>
}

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
