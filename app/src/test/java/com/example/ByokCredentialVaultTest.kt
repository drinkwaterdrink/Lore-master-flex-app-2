package com.example

import com.example.data.AesKeyProvider
import com.example.data.ByokCredentialVault
import com.example.data.InMemoryCredentialBackend
import com.example.data.JvmAesKeyProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.SecretKey

class ByokCredentialVaultTest {
    @Test
    fun encryptsPersistedKeysAndNeverStoresPlaintext() {
        val backend = InMemoryCredentialBackend()
        val keyProvider = JvmAesKeyProvider()
        val vault = ByokCredentialVault(backend, keyProvider)

        assertTrue(vault.saveKey("p1", "sk-secret-token-1234", sessionOnly = false))
        val stored = backend.get("key_p1")
        assertNotNull(stored)
        assertTrue(stored!!.startsWith("v1:"))
        assertFalse(stored.contains("sk-secret-token-1234"))

        // Fresh instance simulates app restart with the same Keystore key
        val restarted = ByokCredentialVault(backend, keyProvider)
        assertEquals("sk-secret-token-1234", restarted.readKey("p1"))
    }

    @Test
    fun sessionOnlyKeyStaysInMemoryAndClearsPersistedDiskEntry() {
        val backend = InMemoryCredentialBackend()
        val keyProvider = JvmAesKeyProvider()
        val vault = ByokCredentialVault(backend, keyProvider)

        assertTrue(vault.saveKey("p2", "sk-disk-first", sessionOnly = false))
        assertNotNull(backend.get("key_p2"))

        assertTrue(vault.saveKey("p2", "sk-ram-only", sessionOnly = true))
        assertNull(backend.get("key_p2"))
        assertEquals("sk-ram-only", vault.readKey("p2"))

        val restarted = ByokCredentialVault(backend, keyProvider)
        assertEquals("", restarted.readKey("p2"))
    }

    @Test
    fun legacyMigrationRefusesScrubWhenKeyProviderFailsAndPreservesSessionFallback() {
        val backend = InMemoryCredentialBackend()
        val failingKeyProvider = object : AesKeyProvider {
            override fun getOrCreateKey(): SecretKey {
                throw IllegalStateException("Keystore unavailable")
            }
        }
        val vault = ByokCredentialVault(backend, failingKeyProvider)

        assertFalse(vault.migrateLegacyPlaintextKey("p3", "sk-legacy-plain"))
        assertNull(backend.get("key_p3"))
        assertEquals("sk-legacy-plain", vault.readKey("p3"))
    }
}
