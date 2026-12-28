package com.example.data

import android.content.Context
import java.io.File
import java.security.MessageDigest
import java.util.UUID

enum class AssetOrigin {
    IMPORTED,
    AUTHOR_REPLACED,
    GENERATED_PLACEHOLDER
}

data class StoredAssetDescriptor(
    val assetId: String = UUID.randomUUID().toString(),
    val contentHash: String,
    val mimeType: String,
    val byteSize: Long,
    val originalFilename: String,
    val origin: AssetOrigin = AssetOrigin.IMPORTED,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Dedicated repository for bit-for-bit media preservation (F-09).
 * - Stores imported portrait and archive asset streams in app-private storage.
 * - Keyed by SHA-256 content hash so identical assets are deduplicated.
 * - Re-exporting an imported card without image changes reuses the exact source byte stream bit-for-bit.
 */
class AssetRepository(private val context: Context) {

    private val assetDir: File
        get() = File(context.filesDir, "loremaster_assets").apply {
            if (!exists()) mkdirs()
        }

    fun storeAsset(
        bytes: ByteArray,
        filename: String = "portrait.png",
        mimeType: String = "image/png",
        origin: AssetOrigin = AssetOrigin.IMPORTED
    ): StoredAssetDescriptor {
        val hash = computeSha256(bytes)
        val file = File(assetDir, "$hash.bin")
        if (!file.exists()) {
            file.writeBytes(bytes)
        }
        return StoredAssetDescriptor(
            contentHash = hash,
            mimeType = mimeType,
            byteSize = bytes.size.toLong(),
            originalFilename = filename,
            origin = origin
        )
    }

    fun storeAssetBytes(bytes: ByteArray): String {
        return storeAsset(bytes).contentHash
    }

    companion object {
        private val SHA256_HEX = Regex("^[a-fA-F0-9]{64}$")

        fun isValidContentHash(contentHash: String): Boolean {
            return SHA256_HEX.matches(contentHash.trim())
        }
    }

    fun loadAssetBytes(contentHash: String): ByteArray? {
        val cleanHash = contentHash.trim()
        if (!isValidContentHash(cleanHash)) return null
        val file = File(assetDir, "$cleanHash.bin")
        return if (file.exists() && file.isFile) {
            runCatching { file.readBytes() }.getOrNull()
        } else {
            null
        }
    }

    fun hasAsset(contentHash: String): Boolean {
        val cleanHash = contentHash.trim()
        if (!isValidContentHash(cleanHash)) return false
        val file = File(assetDir, "$cleanHash.bin")
        return file.exists() && file.length() > 0
    }

    fun cleanupUnreferencedAssets(referencedHashes: Set<String>): Int {
        var removedCount = 0
        assetDir.listFiles()?.forEach { file ->
            val hash = file.name.substringBeforeLast(".")
            if (hash !in referencedHashes) {
                if (file.delete()) removedCount++
            }
        }
        return removedCount
    }

    companion object {
        fun computeSha256(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256")
            val hashBytes = digest.digest(bytes)
            return hashBytes.joinToString("") { "%02x".format(it) }
        }
    }
}
