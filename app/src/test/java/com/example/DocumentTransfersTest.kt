package com.example

import com.example.data.DocumentExportStore
import com.example.data.DocumentImportRequest
import com.example.data.readImportBytes
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.InputStream

class DocumentTransfersTest {
    @get:Rule val temporaryFolder = TemporaryFolder()

    @Test
    fun importModeAndDestinationRoundTripThroughSavedState() {
        val newWorld = DocumentImportRequest(worldId = null)
        val merge = DocumentImportRequest(worldId = "picked-world")
        assertEquals(newWorld, DocumentImportRequest.decode(newWorld.encode()))
        assertEquals(merge, DocumentImportRequest.decode(merge.encode()))
        assertNull(DocumentImportRequest.decode(null))
        assertNull(DocumentImportRequest.decode("merge:"))
        assertNull(DocumentImportRequest.decode("unexpected"))
    }

    @Test
    fun stagedExportSurvivesStoreRecreationAndCanBeDiscarded() {
        val folder = temporaryFolder.newFolder()
        val expected = byteArrayOf(1, 2, 3)
        val id = DocumentExportStore(folder).stage(expected)
        val recreated = DocumentExportStore(folder)
        assertArrayEquals(expected, recreated.open(id).use { it.readBytes() })
        recreated.discard(id)
        assertThrows(IllegalStateException::class.java) { recreated.open(id) }
        assertThrows(IllegalStateException::class.java) { recreated.open("../outside") }
    }

    @Test
    fun oldStagedExportsAreExpired() {
        val folder = temporaryFolder.newFolder()
        val store = DocumentExportStore(folder)
        val id = store.stage(byteArrayOf(1))
        val staged = File(folder, id)
        val now = staged.lastModified() + 25 * 60 * 60 * 1000L
        assertThrows(IllegalStateException::class.java) { store.open(id, now) }
    }

    @Test
    fun fileLimitUsesActualBytesWhenTheStreamDoesNotReportSize() {
        fun unknownSizeInput(size: Int) = object : InputStream() {
            private var remaining = size
            override fun read(): Int = if (remaining-- > 0) 65 else -1
        }
        assertArrayEquals(ByteArray(16) { 65 }, unknownSizeInput(16).readImportBytes(limit = 16))
        assertThrows(IllegalArgumentException::class.java) { unknownSizeInput(17).readImportBytes(limit = 16) }
    }
}
