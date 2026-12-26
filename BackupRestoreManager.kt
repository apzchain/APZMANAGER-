package com.apz.manager.backup

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

sealed class RestoreStatus {
    data class Submitted(val sessionId: Int) : RestoreStatus()
    data object InstallPermissionRequired : RestoreStatus()
}

class BackupRestoreManager(private val context: Context) {
    fun restore(repository: BackupRepository, encryptedFile: File): RestoreStatus {
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            context.startActivity(Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return RestoreStatus.InstallPermissionRequired
        }
        val zipFile = repository.decryptToCache(encryptedFile)
        val stage = File(context.cacheDir, "apz-restore-stage-${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val apkFiles = mutableListOf<File>()
            ZipFile(zipFile).use { zip ->
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory) continue
                    val name = entry.name.replace('\\', '/')
                    require(!name.startsWith("/") && name.split('/').none { it == ".." }) { "مسیر نامعتبر در آرشیو." }
                    if (name.startsWith("apk/") && name.endsWith(".apk", true)) {
                        val out = File(stage, name.substringAfterLast('/'))
                        zip.getInputStream(entry).use { input -> FileOutputStream(out).use { input.copyTo(it) } }
                        apkFiles += out
                    }
                }
            }
            require(apkFiles.isNotEmpty()) { "هیچ APK در بکاپ وجود ندارد." }
            require(apkFiles.size == 1 || apkFiles.any { it.name.equals("base.apk", true) }) {
                "base.apk در بکاپ چندبخشی موجود نیست."
            }

            val installer = context.packageManager.packageInstaller
            val id = installer.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL))
            try {
                installer.openSession(id).use { session ->
                    apkFiles.forEach { apk ->
                        session.openWrite(apk.name, 0, apk.length()).use { output ->
                            apk.inputStream().use { it.copyTo(output) }
                            session.fsync(output)
                        }
                    }
                    val callback = Intent(context, com.apz.manager.installer.InstallStatusReceiver::class.java)
                    val pending = android.app.PendingIntent.getBroadcast(
                        context, id + 300000, callback,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
                    )
                    session.commit(pending.intentSender)
                }
            } catch (e: Exception) {
                runCatching { installer.abandonSession(id) }
                throw e
            }
            return RestoreStatus.Submitted(id)
        } finally {
            zipFile.delete()
            stage.deleteRecursively()
        }
    }
}
