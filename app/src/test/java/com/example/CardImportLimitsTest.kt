package com.example

import com.example.data.ImportLimitException
import com.example.data.LorebookAndCardCodec
import com.example.data.MAX_CARD_METADATA_BYTES
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.zip.DeflaterOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class CardImportLimitsTest {
    @Test
    fun charxKeepsCardLoreAndCanonicalPortrait() {
        val fallback = byteArrayOf(1, 2, 3)
        val canonical = byteArrayOf(4, 5, 6)
        val bytes = zip {
            file("card.json", """{"spec":"chara_card_v3","data":{"name":"Harbor Keeper"}}""".toByteArray())
            file("lorebooks/harbor.json", """{"entries":{"7":{"uid":7,"comment":"Harbor","key":["harbor"],"content":"A city by the sea."}}}""".toByteArray())
            file("assets/icon/preview.jpg", fallback)
            file("assets/icon/images/main.png", canonical)
            file("assets/emotion/images/happy.png", byteArrayOf(7, 8))
        }
        val imported = LorebookAndCardCodec.importCardDocument(bytes, "harbor.charx")
        assertEquals("Harbor Keeper", imported.card?.name)
        assertEquals("Harbor", imported.lorebook?.entries?.single()?.comment)
        assertTrue(imported.card?.expressions.orEmpty().any { it.emotion == "happy" })
        assertArrayEquals(canonical, imported.portraitBytes)
    }

    @Test
    fun expandedBytesAreCountedEvenForUnusedAssets() {
        val bytes = zip {
            file("card.json", """{"spec":"chara_card_v3","data":{"name":"Keeper"}}""".toByteArray())
            putNextEntry(ZipEntry("assets/unused.bin"))
            val block = ByteArray(1024 * 1024)
            repeat(65) { write(block) }
            closeEntry()
        }
        val error = assertThrows(ImportLimitException::class.java) {
            LorebookAndCardCodec.importCardDocument(bytes, "large.charx")
        }
        assertTrue(error.message.orEmpty().contains("64 MiB"))
    }

    @Test
    fun entryCountAndMetadataLimitsRejectTheWholeArchive() {
        val tooMany = zip {
            repeat(513) { file("extras/$it.bin", byteArrayOf()) }
        }
        val largeMetadata = zip {
            file("card.json", ByteArray(MAX_CARD_METADATA_BYTES + 1))
        }
        assertThrows(ImportLimitException::class.java) {
            LorebookAndCardCodec.importCardDocument(tooMany, "many.charx")
        }
        assertThrows(ImportLimitException::class.java) {
            LorebookAndCardCodec.importCardDocument(largeMetadata, "metadata.charx")
        }
    }

    @Test
    fun compressedPngMetadataHasItsOwnLimit() {
        val compressed = ByteArrayOutputStream().apply {
            DeflaterOutputStream(this).use { it.write(ByteArray(MAX_CARD_METADATA_BYTES + 1)) }
        }.toByteArray()
        val png = ByteArrayOutputStream().apply {
            val stream = DataOutputStream(this)
            stream.write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            stream.writeInt(9 + compressed.size)
            stream.writeBytes("iTXt")
            stream.writeBytes("ccv3")
            stream.write(byteArrayOf(0, 1, 0, 0, 0))
            stream.write(compressed)
            stream.writeInt(0)
        }.toByteArray()
        assertThrows(ImportLimitException::class.java) {
            LorebookAndCardCodec.importCardDocument(png, "metadata.png")
        }
    }

    private fun zip(writeEntries: ZipOutputStream.() -> Unit): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { it.writeEntries() }
        return output.toByteArray()
    }

    private fun ZipOutputStream.file(name: String, bytes: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(bytes)
        closeEntry()
    }
}
