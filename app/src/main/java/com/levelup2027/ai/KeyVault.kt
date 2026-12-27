package com.levelup2027.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

sealed interface KeyInfo {
    data object Missing : KeyInfo
    data class Saved(val lastFour: String) : KeyInfo

    /** A file is there but cannot be decrypted, for example after the Keystore key was lost. */
    data object Lost : KeyInfo
}

/**
 * API keys, encrypted with an AES-GCM key that never leaves the Android Keystore. The files
 * are in the no-backup folder. Nothing here logs or passes on an exception.
 */
class KeyVault(private val context: Context) {
    private fun file(provider: CoachProviderId) =
        AtomicFile(File(context.noBackupFilesDir, "coach_${provider.name.lowercase()}.bin"))

    @Synchronized
    fun save(provider: CoachProviderId, apiKey: String): Boolean =
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // The Keystore picks a fresh random IV on every encryption.
            cipher.init(Cipher.ENCRYPT_MODE, existingKey() ?: createKey())
            cipher.updateAAD(provider.name.toByteArray())
            val encrypted = cipher.doFinal(apiKey.toByteArray())
            val iv = cipher.iv
            write(file(provider), byteArrayOf(iv.size.toByte()) + iv + encrypted)
            true
        } catch (e: GeneralSecurityException) {
            false
        } catch (e: IOException) {
            false
        } catch (e: RuntimeException) {
            // The Keystore reports some failures as ProviderException.
            false
        }

    @Synchronized
    fun read(provider: CoachProviderId): String? =
        try {
            val bytes = file(provider).readFully()
            val ivSize = bytes[0].toInt()
            val key = existingKey()
            if (key == null) {
                null
            } else {
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 1, ivSize))
                cipher.updateAAD(provider.name.toByteArray())
                String(cipher.doFinal(bytes, 1 + ivSize, bytes.size - 1 - ivSize))
            }
        } catch (e: GeneralSecurityException) {
            null
        } catch (e: IOException) {
            null
        } catch (e: RuntimeException) {
            null
        }

    fun info(provider: CoachProviderId): KeyInfo {
        val key = read(provider)
        return when {
            key != null -> KeyInfo.Saved(key.takeLast(4))
            file(provider).baseFile.exists() -> KeyInfo.Lost
            else -> KeyInfo.Missing
        }
    }

    @Synchronized
    fun delete(provider: CoachProviderId) {
        file(provider).delete()
    }

    private fun write(target: AtomicFile, bytes: ByteArray) {
        val stream: FileOutputStream = target.startWrite()
        try {
            stream.write(bytes)
            target.finishWrite(stream)
        } catch (e: IOException) {
            target.failWrite(stream)
            throw e
        }
    }

    private fun existingKey(): SecretKey? {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        return store.getKey(ALIAS, null) as? SecretKey
    }

    private fun createKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "coach_key_vault"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
