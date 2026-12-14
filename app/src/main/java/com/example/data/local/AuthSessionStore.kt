package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.sessionDataStore by preferencesDataStore(name = "ivanna_secure_session")

data class PersistedAuthTokens(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String,
    val displayName: String
)

class AuthSessionStore(private val context: Context) {

    private val keyAccess = stringPreferencesKey("enc_access")
    private val keyRefresh = stringPreferencesKey("enc_refresh")
    private val keyUserId = stringPreferencesKey("enc_uid")
    private val keyEmail = stringPreferencesKey("enc_email")
    private val keyDisplay = stringPreferencesKey("enc_display")

    suspend fun saveTokens(tokens: PersistedAuthTokens) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyAccess] = encrypt(tokens.accessToken)
            prefs[keyRefresh] = encrypt(tokens.refreshToken)
            prefs[keyUserId] = encrypt(tokens.userId)
            prefs[keyEmail] = encrypt(tokens.email)
            prefs[keyDisplay] = encrypt(tokens.displayName)
        }
    }

    suspend fun loadTokens(): PersistedAuthTokens? {
        val prefs = context.sessionDataStore.data.first()
        val encAccess = prefs[keyAccess] ?: return null
        val encRefresh = prefs[keyRefresh] ?: return null
        val encUid = prefs[keyUserId] ?: return null
        val encEmail = prefs[keyEmail] ?: ""
        val encDisplay = prefs[keyDisplay] ?: ""

        return runCatching {
            PersistedAuthTokens(
                accessToken = decrypt(encAccess),
                refreshToken = decrypt(encRefresh),
                userId = decrypt(encUid),
                email = if (encEmail.isNotBlank()) decrypt(encEmail) else "",
                displayName = if (encDisplay.isNotBlank()) decrypt(encDisplay) else "Ivanna"
            )
        }.getOrNull()
    }

    suspend fun clear() {
        context.sessionDataStore.edit { it.clear() }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val decrypted = cipher.doFinal(ciphertext)
        return String(decrypted, Charsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "ivanna_world_session_aes"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
