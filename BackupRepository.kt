package com.apz.manager.backup

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.json.JSONObject

data class BackupItem(val file: File, val packageName: String, val apkCount: Int, val sha256: String)

class BackupRepository(private val context: Context) {
    private val crypto = BackupCrypto()
    private val directory = File(context.getExternalFilesDir(null) ?: context.filesDir, "APZBackups")

    @Suppress("DEPRECATION")
    fun createBackup(packageName: String, obbTreeUri: Uri? = null): BackupItem {
        require(packageName.isNotBlank()) { "شناسه بسته خالی است." }
        val pm = context.packageManager
        val app = if (Build.VERSION.SDK_INT >= 33)
            pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        else pm.getApplicationInfo(packageName, 0)

        val paths = (listOf(app.sourceDir) + app.splitSourceDirs.orEmpty()).distinct()
        require(paths.isNotEmpty() && paths.all { File(it).canRead() }) { "فایل APK برنامه قابل خواندن نیست." }

        directory.mkdirs()
        val safeName = packageName.replace(Regex("[^A-Za-z0-9_.-]"), "_")
        val stamp = System.currentTimeMillis()
        val plain = File(context.cacheDir, "apz-$stamp.zip")
        val encrypted = File(directory, "${safeName}_$stamp.apzbkp")
        val hashes = JSONObject()
        try {
            ZipOutputStream(FileOutputStream(plain)).use { zip ->
                paths.forEachIndexed { index, path ->
                    val entryName = if (index == 0) "apk/base.apk" else "apk/split_$index.apk"
                    val digest = MessageDigest.getInstance("SHA-256")
                    zip.putNextEntry(ZipEntry(entryName))
                    File(path).inputStream().use { input ->
                        val buffer = ByteArray(8192)
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            digest.update(buffer, 0, n)
                            zip.write(buffer, 0, n)
                        }
                    }
                    zip.closeEntry()
                    hashes.put(entryName, digest.digest().toHex())
                }
                if (obbTreeUri != null) {
                    val tree = DocumentFile.fromTreeUri(context, obbTreeUri)
                        ?: throw IllegalArgumentException("پوشه OBB انتخاب‌شده معتبر نیست.")
                    require(tree.isDirectory) { "مسیر OBB باید یک پوشه باشد." }
                    addObbFilesToZip(tree, "", zip, hashes)
                }
                val manifest = JSONObject()
                    .put("format", "APZ-Backup-1")
                    .put("packageName", packageName)
                    .put("createdAt", stamp)
                    .put("files", hashes)
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            val archiveHash = sha256(plain)
            crypto.encrypt(plain, encrypted)
            return BackupItem(encrypted, packageName, paths.size, archiveHash)
        } finally {
            plain.delete()
        }
    }

    fun backups(): List<File> = directory.listFiles { f -> f.isFile && f.extension == "apzbkp" }
        .orEmpty().sortedByDescending { it.lastModified() }

    fun decryptToCache(file: File): File {
        require(file.isFile && file.extension == "apzbkp")
        val out = File(context.cacheDir, "apz-restore-${System.currentTimeMillis()}.zip")
        crypto.decrypt(file, out)
        return out
    }

    fun directory() = directory


    private fun addObbFilesToZip(
        directory: DocumentFile,
        parent: String,
        zip: ZipOutputStream,
        hashes: JSONObject
    ) {
        for (child in directory.listFiles()) {
            val safe = (child.name ?: continue).replace('/', '_')
            if (safe.isBlank() || safe == "." || safe == "..") continue
            val relative = if (parent.isBlank()) safe else "$parent/$safe"
            if (child.isDirectory) {
                addObbFilesToZip(child, relative, zip, hashes)
            } else if (child.isFile) {
                val entryName = "obb/$relative"
                val digest = MessageDigest.getInstance("SHA-256")
                zip.putNextEntry(ZipEntry(entryName))
                context.contentResolver.openInputStream(child.uri)?.use { input ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        digest.update(buffer, 0, n)
                        zip.write(buffer, 0, n)
                    }
                } ?: throw IllegalStateException("خواندن فایل OBB ممکن نیست: $safe")
                zip.closeEntry()
                hashes.put(entryName, digest.digest().toHex())
            }
        }
    }

    fun exportObbToTree(encryptedFile: File, treeUri: Uri): Int {
        val plain = decryptToCache(encryptedFile)
        var copied = 0
        try {
            val rootTree = DocumentFile.fromTreeUri(context, treeUri)
                ?: throw IllegalArgumentException("پوشه مقصد معتبر نیست.")
            ZipFile(plain).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory || !entry.name.startsWith("obb/")) continue
                    val parts = entry.name.removePrefix("obb/").split('/').filter { it.isNotBlank() }
                    require(parts.isNotEmpty() && parts.none { it == "." || it == ".." }) {
                        "مسیر OBB نامعتبر است."
                    }
                    var parent = rootTree
                    parts.dropLast(1).forEach { part ->
                        parent = parent.findFile(part) ?: parent.createDirectory(part)
                        require(parent.isDirectory) { "ساخت پوشه مقصد ممکن نیست." }
                    }
                    val fileName = parts.last()
                    parent.findFile(fileName)?.delete()
                    val output = parent.createFile("application/octet-stream", fileName)
                        ?: throw IllegalStateException("ایجاد فایل OBB ممکن نیست: $fileName")
                    context.contentResolver.openOutputStream(output.uri)?.use { out ->
                        zip.getInputStream(entry).use { it.copyTo(out) }
                    } ?: throw IllegalStateException("نوشتن فایل OBB ممکن نیست: $fileName")
                    copied++
                }
            }
            return copied
        } finally {
            plain.delete()
        }
    }
\n    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().toHex()
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
