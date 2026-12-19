package com.imsuvajit.tael.sync

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Self-contained client-side AES-256-GCM encryption for cloud sync & backups.
 *
 * Binary format (54-byte header + ciphertext + 16-byte GCM tag):
 *   [0..5]   Magic "MMENC1" (6 bytes)
 *   [6..9]   PBKDF2 iterations (Int, big-endian, 4 bytes)
 *   [10..25] KDF salt (16 bytes)
 *   [26..41] Per-file random sub-salt (16 bytes)
 *   [42..53] AES-GCM IV (12 bytes)
 *   [54..]   AES-256-GCM ciphertext + 128-bit auth tag (header bound as AAD)
 */
object CloudCrypto {
    private val MAGIC = "MMENC1".toByteArray(Charsets.US_ASCII)
    private const val ITERATIONS_OFFSET = 6
    private const val KDF_SALT_OFFSET = 10
    private const val KDF_SALT_LEN = 16
    private const val FILE_SALT_LEN = 16
    private const val IV_LEN = 12
    private const val HEADER_LEN = 6 + 4 + KDF_SALT_LEN + FILE_SALT_LEN + IV_LEN
    private const val GCM_TAG_LEN = 16
    private const val GCM_TAG_BITS = 128
    private const val MIN_ENCRYPTED_LEN = HEADER_LEN + GCM_TAG_LEN
    private const val DEFAULT_ITERATIONS = 600_000
    private val FILE_KEY_DOMAIN = "MMENC1-FILE-KEY".toByteArray(Charsets.US_ASCII)
    private val CACHE_KEY_DOMAIN = "MMENC1-CACHE-ID".toByteArray(Charsets.US_ASCII)
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    private val secureRandom = SecureRandom()
    private var cacheGeneration = 0L

    private val keyCache = object : LinkedHashMap<String, ByteArray>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            if (size > 4) {
                eldest?.value?.fill(0)
                return true
            }
            return false
        }
    }

    fun clearKeyCache() {
        synchronized(keyCache) {
            cacheGeneration++
            keyCache.values.forEach { it.fill(0) }
            keyCache.clear()
        }
    }

    private fun hasMagic(data: ByteArray): Boolean {
        if (data.size < MAGIC.size) return false
        for (i in MAGIC.indices) {
            if (data[i] != MAGIC[i]) return false
        }
        return true
    }

    fun isEncrypted(data: ByteArray): Boolean =
        data.size >= MIN_ENCRYPTED_LEN && hasMagic(data)

    fun extractKdfSalt(data: ByteArray?): ByteArray? {
        if (data == null || !isEncrypted(data)) return null
        return data.copyOfRange(KDF_SALT_OFFSET, KDF_SALT_OFFSET + KDF_SALT_LEN)
    }

    fun encrypt(
        plaintext: ByteArray,
        passphrase: String,
        kdfSalt: ByteArray? = null
    ): ByteArray {
        require(passphrase.isNotBlank()) { "Encryption passphrase cannot be blank." }

        val salt = if (kdfSalt != null && kdfSalt.size == KDF_SALT_LEN) {
            kdfSalt.copyOf()
        } else {
            randomBytes(KDF_SALT_LEN)
        }
        val fileSalt = randomBytes(FILE_SALT_LEN)
        val iv = randomBytes(IV_LEN)

        val header = ByteBuffer.allocate(HEADER_LEN)
            .order(ByteOrder.BIG_ENDIAN)
            .put(MAGIC)
            .putInt(DEFAULT_ITERATIONS)
            .put(salt)
            .put(fileSalt)
            .put(iv)
            .array()

        val baseKey = deriveBaseKey(passphrase, salt, DEFAULT_ITERATIONS)
        val ciphertext = try {
            val fileKey = deriveFileKey(baseKey, fileSalt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, fileKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(header)
            cipher.doFinal(plaintext)
        } finally {
            baseKey.fill(0)
        }

        val output = ByteArray(header.size + ciphertext.size)
        System.arraycopy(header, 0, output, 0, header.size)
        System.arraycopy(ciphertext, 0, output, header.size, ciphertext.size)
        return output
    }

    fun decryptIfNeeded(
        data: ByteArray,
        passphrase: String,
        requireEncrypted: Boolean = false
    ): ByteArray {
        if (!hasMagic(data)) {
            if (requireEncrypted) {
                throw IllegalStateException(
                    "Cloud file is not encrypted, but End-to-End Encryption is required for this vault."
                )
            }
            return data
        }

        if (data.size < MIN_ENCRYPTED_LEN) {
            throw IllegalStateException("Encrypted cloud file is incomplete or corrupted.")
        }
        if (passphrase.isBlank()) {
            throw IllegalStateException(
                "Cloud data is encrypted. Enter your Encryption Passphrase in Cloud Sync settings."
            )
        }

        val header = data.copyOfRange(0, HEADER_LEN)
        val buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN)
        buf.position(ITERATIONS_OFFSET)
        val iterations = buf.int
        if (iterations !in 10_000..2_000_000) {
            throw IllegalStateException("Unsupported encryption parameters in cloud file.")
        }

        val salt = ByteArray(KDF_SALT_LEN).also { buf.get(it) }
        val fileSalt = ByteArray(FILE_SALT_LEN).also { buf.get(it) }
        val iv = ByteArray(IV_LEN).also { buf.get(it) }

        val baseKey = deriveBaseKey(passphrase, salt, iterations)
        return try {
            val fileKey = deriveFileKey(baseKey, fileSalt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, fileKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(header)
            cipher.doFinal(data, HEADER_LEN, data.size - HEADER_LEN)
        } catch (_: AEADBadTagException) {
            throw IllegalStateException("Wrong Encryption Passphrase or corrupted cloud file.")
        } catch (_: BadPaddingException) {
            throw IllegalStateException("Wrong Encryption Passphrase or corrupted cloud file.")
        } finally {
            baseKey.fill(0)
        }
    }

    private fun deriveBaseKey(passphrase: String, salt: ByteArray, iterations: Int): ByteArray {
        val cacheId = buildCacheId(passphrase, salt, iterations)
        val startGen: Long
        synchronized(keyCache) {
            keyCache[cacheId]?.let { return it.copyOf() }
            startGen = cacheGeneration
        }

        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, 256)
        val derived = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
                ?: throw IllegalStateException("Failed to derive encryption key.")
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }

        synchronized(keyCache) {
            if (cacheGeneration == startGen) {
                keyCache.put(cacheId, derived.copyOf())?.fill(0)
            }
        }
        return derived
    }

    private fun deriveFileKey(baseKey: ByteArray, fileSalt: ByteArray): SecretKeySpec {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(baseKey, "HmacSHA256"))
        mac.update(FILE_KEY_DOMAIN)
        val keyBytes = mac.doFinal(fileSalt)
        return try {
            SecretKeySpec(keyBytes, "AES")
        } finally {
            keyBytes.fill(0)
        }
    }

    private fun buildCacheId(passphrase: String, salt: ByteArray, iterations: Int): String {
        val md = MessageDigest.getInstance("SHA-256")
        val passBytes = passphrase.toByteArray(Charsets.UTF_8)
        return try {
            md.update(CACHE_KEY_DOMAIN)
            md.update(intToBigEndian(passBytes.size))
            md.update(passBytes)
            md.update(intToBigEndian(salt.size))
            md.update(salt)
            md.update(intToBigEndian(iterations))
            bytesToHex(md.digest())
        } finally {
            passBytes.fill(0)
        }
    }

    private fun intToBigEndian(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN).putInt(value).array()

    private fun bytesToHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also { secureRandom.nextBytes(it) }
}
