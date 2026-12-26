package com.apz.manager.backup

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.*
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** APZBKP1 | IV length | 12-byte IV | AES-256-GCM ciphertext + tag. */
class BackupCrypto {
    private val alias = "apz_manager_backup_aes_v1"
    private val magic = "APZBKP1".toByteArray(Charsets.US_ASCII)

    fun encrypt(input: File, output: File) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        output.parentFile?.mkdirs()
        DataOutputStream(BufferedOutputStream(FileOutputStream(output))).use { out ->
            out.write(magic)
            out.writeByte(cipher.iv.size)
            out.write(cipher.iv)
            CipherOutputStream(out, cipher).use { encrypted ->
                input.inputStream().use { it.copyTo(encrypted) }
            }
        }
    }

    fun decrypt(input: File, output: File) {
        DataInputStream(BufferedInputStream(FileInputStream(input))).use { data ->
            val header = ByteArray(magic.size)
            data.readFully(header)
            require(header.contentEquals(magic)) { "فرمت فایل بکاپ APZ معتبر نیست." }
            val ivSize = data.readUnsignedByte()
            require(ivSize == 12) { "IV نامعتبر است." }
            val iv = ByteArray(ivSize)
            data.readFully(iv)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            output.parentFile?.mkdirs()
            CipherInputStream(data, cipher).use { decrypted ->
                FileOutputStream(output).use { decrypted.copyTo(it) }
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}
