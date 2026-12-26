package com.apz.manager.backup

import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

object BackupIntegrity {
    fun verify(zipFile: File): List<String> {
        val errors = mutableListOf<String>()
        ZipFile(zipFile).use { zip ->
            val manifestEntry = zip.getEntry("manifest.json")
                ?: return listOf("manifest.json وجود ندارد.")
            val manifest = zip.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
            val hashes = JSONObject(manifest).getJSONObject("files")
            val keys = hashes.keys()
            while (keys.hasNext()) {
                val name = keys.next()
                val expected = hashes.getString(name)
                val entry = zip.getEntry(name)
                if (entry == null) {
                    errors += "فایل $name موجود نیست."
                    continue
                }
                val digest = MessageDigest.getInstance("SHA-256")
                zip.getInputStream(entry).use { input ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        digest.update(buffer, 0, n)
                    }
                }
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actual.equals(expected, true)) errors += "SHA-256 نامعتبر: $name"
            }
        }
        return errors
    }
}
