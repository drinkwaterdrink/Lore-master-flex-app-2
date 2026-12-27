package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface CredentialStorageBackend {
    fun get(key: String): String?
    fun put(key: String, value: String)
    fun remove(key: String)
}

class SharedPrefsCredentialBackend(private val prefs: SharedPreferences) : CredentialStorageBackend {
    override fun get(key: String): String? = prefs.getString(key, null)
    override fun put(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

class InMemoryCredentialBackend : CredentialStorageBackend {
    private val map = ConcurrentHashMap<String, String>()
    override fun get(key: String): String? = map[key]
    override fun put(key: String, value: String) {
        map[key] = value
    }
    override fun remove(key: String) {
        map.remove(key)
    }
}

interface AesKeyProvider {
    fun getOrCreateKey(): SecretKey
}

class AndroidKeystoreAesKeyProvider(
    private val alias: String = DEFAULT_KEY_ALIAS
) : AesKeyProvider {
    override fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val DEFAULT_KEY_ALIAS = "loremaster_byok_aes_v1"
    }
}

class JvmAesKeyProvider(
    private val secretKey: SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
) : AesKeyProvider {
    override fun getOrCreateKey(): SecretKey = secretKey
}

/**
 * Encrypts BYOK provider API keys at rest using AES-256-GCM backed by Android Keystore.
 * Supports session-only (RAM-only) keys and safe legacy plaintext migration that never
 * scrubs an existing plaintext key unless the encrypted copy verifies back identically.
 */
class ByokCredentialVault(
    private val storage: CredentialStorageBackend,
    private val keyProvider: AesKeyProvider
) {
    private val sessionKeys = ConcurrentHashMap<String, String>()

    fun saveKey(profileId: String, plaintext: String, sessionOnly: Boolean): Boolean {
        val storageKey = storageKey(profileId)
        if (plaintext.isBlank()) {
            sessionKeys.remove(profileId)
            storage.remove(storageKey)
            return true
        }
        if (sessionOnly) {
            sessionKeys[profileId] = plaintext
            storage.remove(storageKey)
            return true
        }
        sessionKeys.remove(profileId)
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keyProvider.getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val envelope = "$VERSION_PREFIX${iv.toHexString()}:${encrypted.toHexString()}"
            storage.put(storageKey, envelope)
            readPersistedKey(profileId) == plaintext
        }.getOrElse {
            // Preserve usability for the active session without silently losing the key
            sessionKeys[profileId] = plaintext
            false
        }
    }

    fun readKey(profileId: String): String =
        sessionKeys[profileId] ?: readPersistedKey(profileId) ?: ""

    fun deleteKey(profileId: String) {
        sessionKeys.remove(profileId)
        storage.remove(storageKey(profileId))
    }

    fun migrateLegacyPlaintextKey(profileId: String, legacyPlaintext: String): Boolean {
        if (legacyPlaintext.isBlank()) return true
        val existing = readPersistedKey(profileId)
        if (!existing.isNullOrBlank()) return true
        return saveKey(profileId, legacyPlaintext, sessionOnly = false) &&
            readPersistedKey(profileId) == legacyPlaintext
    }

    internal fun readPersistedKey(profileId: String): String? {
        val raw = storage.get(storageKey(profileId)) ?: return null
        if (!raw.startsWith(VERSION_PREFIX)) return null
        val payload = raw.removePrefix(VERSION_PREFIX)
        val sepIdx = payload.indexOf(':')
        if (sepIdx <= 0 || sepIdx >= payload.lastIndex) return null
        return runCatching {
            val iv = payload.substring(0, sepIdx).hexToByteArray()
            val ciphertext = payload.substring(sepIdx + 1).hexToByteArray()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keyProvider.getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun storageKey(profileId: String): String = "key_$profileId"

    companion object {
        const val VAULT_PREFS_NAME = "loremaster_byok_vault"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val VERSION_PREFIX = "v1:"
        private const val GCM_TAG_BITS = 128

        fun createAndroid(context: Context): ByokCredentialVault {
            val prefs = context.getSharedPreferences(VAULT_PREFS_NAME, Context.MODE_PRIVATE)
            return ByokCredentialVault(
                storage = SharedPrefsCredentialBackend(prefs),
                keyProvider = AndroidKeystoreAesKeyProvider()
            )
        }
    }
}

private fun ByteArray.toHexString(): String {
    val chars = CharArray(size * 2)
    val digits = "0123456789abcdef"
    for (i in indices) {
        val v = this[i].toInt() and 0xFF
        chars[i * 2] = digits[v ushr 4]
        chars[i * 2 + 1] = digits[v and 0x0F]
    }
    return String(chars)
}

private fun String.hexToByteArray(): ByteArray {
    require(length % 2 == 0) { "Invalid hex length" }
    val out = ByteArray(length / 2)
    for (i in out.indices) {
        val hi = digitHex(this[i * 2])
        val lo = digitHex(this[i * 2 + 1])
        out[i] = ((hi shl 4) or lo).toByte()
    }
    return out
}

private fun digitHex(ch: Char): Int = when (ch) {
    in '0'..'9' -> ch - '0'
    in 'a'..'f' -> ch - 'a' + 10
    in 'A'..'F' -> ch - 'A' + 10
    else -> throw IllegalArgumentException("Invalid hex char: $ch")
}
