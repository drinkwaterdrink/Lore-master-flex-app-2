package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID

internal const val MAX_DOCUMENT_IMPORT_BYTES = 32 * 1024 * 1024

internal fun InputStream.readImportBytes(limit: Int = MAX_DOCUMENT_IMPORT_BYTES): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) return output.toByteArray()
        if (count > limit - total) {
            throw IllegalArgumentException("The selected file exceeds the ${limit / (1024 * 1024)} MiB import limit.")
        }
        output.write(buffer, 0, count)
        total += count
    }
}

/** A small saved-state value identifies the destination independently of navigation. */
internal data class DocumentImportRequest(val worldId: String?) {
    fun encode(): String = worldId?.let { "merge:$it" } ?: "new"

    companion object {
        fun decode(value: String?): DocumentImportRequest? = when {
            value == "new" -> DocumentImportRequest(worldId = null)
            value?.startsWith("merge:") == true ->
                value.substringAfter(':').takeIf { it.isNotBlank() }?.let(::DocumentImportRequest)
            else -> null
        }
    }
}

/** Files hold prepared exports so Android saved state contains only an operation ID. */
internal class DocumentExportStore(private val directory: File) {
    fun stage(bytes: ByteArray, now: Long = System.currentTimeMillis()): String {
        if (!directory.mkdirs() && !directory.isDirectory) {
            error("Could not open temporary export storage.")
        }
        directory.listFiles()?.filter { file ->
            file.isFile && validId(file.name) && expired(file, now)
        }?.forEach { it.delete() }

        val id = UUID.randomUUID().toString()
        val file = File(directory, id)
        try {
            file.writeBytes(bytes)
        } catch (error: Exception) {
            file.delete()
            throw error
        }
        return id
    }

    fun open(id: String, now: Long = System.currentTimeMillis()): InputStream {
        val file = fileFor(id)
        if (!file.isFile || expired(file, now)) {
            file.delete()
            error("The prepared export is unavailable. Prepare it again and retry.")
        }
        return file.inputStream()
    }

    fun discard(id: String) {
        if (validId(id)) fileFor(id).delete()
    }

    private fun fileFor(id: String): File {
        check(validId(id)) { "The export request is invalid. Prepare the file again." }
        return File(directory, id)
    }

    private fun validId(id: String): Boolean =
        runCatching { UUID.fromString(id).toString() == id }.getOrDefault(false)

    private fun expired(file: File, now: Long): Boolean =
        now - file.lastModified() > 24 * 60 * 60 * 1000L
}

internal fun resolveSafDisplayName(context: Context, uri: Uri, fallback: String): String {
    val name = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
    if (!name.isNullOrBlank()) return name
    val segment = uri.lastPathSegment?.substringAfterLast("/")?.substringAfterLast(":")
    return segment?.takeIf { it.isNotBlank() && it.contains(".") } ?: fallback
}
