package com.example.data

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

internal const val MAX_CARD_METADATA_BYTES = 4 * 1024 * 1024
internal const val MAX_CARD_PORTRAIT_BYTES = 16 * 1024 * 1024

internal class ImportLimitException(message: String) : IllegalArgumentException(message)

internal class CardArchiveReader(private val input: ZipInputStream) {
    private val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    private var expandedBytes = 0
    private var retainedMetadataBytes = 0

    fun forEachEntry(visit: (name: String) -> Unit) {
        var count = 0
        while (true) {
            val entry = input.nextEntry ?: return
            if (++count > 512) throw ImportLimitException("Card archives can contain up to 512 files and folders.")
            if (!entry.isDirectory) visit(entry.name)
            // Drain ignored files through the same counter without retaining their bytes.
            copyEntry()
            input.closeEntry()
        }
    }

    fun readMetadata(): String {
        val output = ByteArrayOutputStream()
        copyEntry(output, MAX_CARD_METADATA_BYTES, "Each card metadata file is limited to 4 MiB.", countAsMetadata = true)
        return output.toString(Charsets.UTF_8.name())
    }

    fun readPortrait(): ByteArray {
        val output = ByteArrayOutputStream()
        copyEntry(output, MAX_CARD_PORTRAIT_BYTES, "The bundled portrait exceeds the 16 MiB limit.")
        return output.toByteArray()
    }

    private fun copyEntry(
        output: ByteArrayOutputStream? = null,
        limit: Int = Int.MAX_VALUE,
        limitMessage: String = "",
        countAsMetadata: Boolean = false
    ) {
        var entryBytes = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return
            expandedBytes += count
            entryBytes += count
            if (expandedBytes > 64 * 1024 * 1024) {
                throw ImportLimitException("Card archives are limited to 64 MiB after unpacking.")
            }
            if (entryBytes > limit) throw ImportLimitException(limitMessage)
            if (countAsMetadata) {
                retainedMetadataBytes += count
                if (retainedMetadataBytes > 12 * 1024 * 1024) {
                    throw ImportLimitException("Combined card and lorebook metadata is limited to 12 MiB.")
                }
            }
            output?.write(buffer, 0, count)
        }
    }
}

internal fun InputStream.readCardPngMetadata(): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val count = read(buffer)
        if (count < 0) return output.toByteArray()
        if (count > MAX_CARD_METADATA_BYTES - output.size()) {
            throw ImportLimitException("Embedded PNG card metadata is limited to 4 MiB.")
        }
        output.write(buffer, 0, count)
    }
}
