package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.LorebookAndCardCodec
import com.example.data.StarterUniverseSeeds
import com.example.domain.ActivationSimulatorEngine
import com.example.domain.CrossRefAndAuditEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("LoreMaster Flex", appName)
    }

    @Test
    fun `starter universe cross-references and recursive simulator work end-to-end`() {
        val vaelis = StarterUniverseSeeds.createDefaultUniverses().first()
        val mentions = CrossRefAndAuditEngine.scanCrossReferences(vaelis)
        assertTrue("Expected cross-references in Vaelis universe", mentions.isNotEmpty())

        val sim = ActivationSimulatorEngine.simulateActivation(
            project = vaelis,
            sampleInput = "Seraphina Vance steps into the Sunken Ward carrying a contraband chime.",
            maxRecursionDepth = 3
        )
        assertEquals(2, sim.constantEntries.size)
        assertTrue("Expected direct and recursive activations", sim.activatedSteps.size >= 3)
        assertTrue("Expected recursive Depth 1+ step", sim.activatedSteps.any { it.depthLevel >= 1 })
    }

    @Test
    fun `character card PNG tEXt chunk and Lorebook V2 JSON round-trip cleanly`() {
        val vaelis = StarterUniverseSeeds.createDefaultUniverses().first()
        val card = vaelis.characterCards.first()

        val pngBytes = LorebookAndCardCodec.exportCharacterCardPngBytes(card, vaelis.lorebook)
        val extractedJson = LorebookAndCardCodec.extractCharaJsonFromPng(pngBytes)
        assertNotNull("Expected embedded chara JSON in PNG tEXt chunk", extractedJson)

        val (embeddedBook, parsedCard) = LorebookAndCardCodec.parseImportedJson(extractedJson!!)
        assertNotNull(parsedCard)
        assertEquals(card.name, parsedCard?.name)
        assertNotNull(embeddedBook)
        assertEquals(vaelis.lorebook.entries.size, embeddedBook?.entries?.size)
    }

    @Test
    @Config(sdk = [24])
    fun `PNG iTXt character card metadata imports on Android 24`() {
        val cardJson = """{"spec":"chara_card_v3","data":{"name":"Lady Evelina","first_mes":"Welcome to the conservatory.","description":"Botanist of forbidden glasshouses."}}"""
        val b64 = android.util.Base64.encodeToString(cardJson.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        val itxtData = java.io.ByteArrayOutputStream().apply {
            write("ccv3".toByteArray(Charsets.ISO_8859_1))
            write(0) // null after keyword
            write(0) // compressionFlag = 0 (uncompressed)
            write(0) // compressionMethod = 0
            write(0) // empty language tag
            write(0) // empty translated keyword
            write(b64.toByteArray(Charsets.UTF_8))
        }.toByteArray()
        val fakePng = java.io.ByteArrayOutputStream().apply {
            // PNG signature
            write(byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A))
            // iTXt chunk
            write(java.nio.ByteBuffer.allocate(4).putInt(itxtData.size).array())
            write("iTXt".toByteArray(Charsets.US_ASCII))
            write(itxtData)
            write(byteArrayOf(0, 0, 0, 0)) // dummy CRC
            // IEND chunk
            write(byteArrayOf(0, 0, 0, 0))
            write("IEND".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf(0, 0, 0, 0))
        }.toByteArray()

        val (_, pngCard) = LorebookAndCardCodec.importUniversalBytes(fakePng, "evelina.png")
        assertNotNull("Expected PNG iTXt card to be extracted", pngCard)
        assertEquals("Lady Evelina", pngCard!!.name)
    }
}
