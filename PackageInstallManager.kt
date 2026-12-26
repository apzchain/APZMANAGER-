package com.apz.manager.installer

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipFile

sealed class InstallPreparation {
    data object PermissionRequired : InstallPreparation()
    data class Ready(val sessionId: Int) : InstallPreparation()
}

/**
 * Uses Android's official PackageInstaller API. It does not bypass user consent.
 * XAPK is treated as a ZIP container: APK entries are staged into one full-install
 * session so base + split APKs are installed together. OBB payloads are not installed.
 */
class PackageInstallManager(private val context: Context) {

    fun canRequestInstallPackages(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun prepareAndCommit(uri: Uri, displayName: String): InstallPreparation {
        if (!canRequestInstallPackages()) return InstallPreparation.PermissionRequired

        val staged = File(context.cacheDir, "install-staging").apply { mkdirs() }
        val apkFiles = if (displayName.lowercase().endsWith(".xapk") ||
            displayName.lowercase().endsWith(".apks") ||
            displayName.lowercase().endsWith(".zip")) {
            extractApks(uri, staged)
        } else {
            listOf(copyUriToFile(uri, File(staged, "selected-${System.nanoTime()}.apk")))
        }

        require(apkFiles.isNotEmpty()) { "آرشیو هیچ فایل APK معتبری ندارد." }
        require(apkFiles.any { it.name.equals("base.apk", true) } || apkFiles.size == 1) {
            "در آرشیو چند APK وجود دارد اما base.apk پیدا نشد."
        }

        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        try {
            installer.openSession(sessionId).use { session ->
                apkFiles.forEachIndexed { index, file ->
                    val entryName = if (apkFiles.size == 1) "base.apk" else file.name
                    file.inputStream().use { input ->
                        session.openWrite(entryName, 0, file.length()).use { output ->
                            input.copyTo(output)
                            session.fsync(output)
                        }
                    }
                }
                val callback = Intent(context, InstallStatusReceiver::class.java)
                    .setAction("com.apz.manager.INSTALL_STATUS")
                val pendingIntent = android.app.PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    callback,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_MUTABLE
                )
                session.commit(pendingIntent.intentSender)
            }
        } catch (t: Throwable) {
            runCatching { installer.abandonSession(sessionId) }
            throw t
        } finally {
            apkFiles.forEach { runCatching { it.delete() } }
        }
        return InstallPreparation.Ready(sessionId)
    }

    private fun copyUriToFile(uri: Uri, destination: File): File {
        context.contentResolver.openInputStream(uri).use { input ->
            requireNotNull(input) { "فایل انتخاب‌شده قابل خواندن نیست." }
            FileOutputStream(destination).use { output -> input.copyTo(output) }
        }
        require(destination.length() > 0) { "فایل انتخاب‌شده خالی است." }
        return destination
    }

    private fun extractApks(uri: Uri, staging: File): List<File> {
        val archive = File(staging, "archive-${System.nanoTime()}.zip")
        copyUriToFile(uri, archive)
        val outputDir = File(staging, "xapk-${System.nanoTime()}").apply { mkdirs() }
        val extracted = mutableListOf<File>()
        try {
            ZipFile(archive).use { zip ->
                val entries = zip.entries()
                var totalBytes = 0L
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    if (entry.isDirectory || !entry.name.lowercase().endsWith(".apk")) continue
                    val safeName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                    require(safeName.isNotBlank() && safeName != "." && safeName != "..") {
                        "نام فایل APK در آرشیو نامعتبر است."
                    }
                    // Preserve base.apk's exact name because the multi-APK
                    // PackageInstaller session requires the base package entry.
                    val preferred = File(outputDir, safeName)
                    val target = if (preferred.exists()) {
                        File(outputDir, "${extracted.size}_$safeName")
                    } else preferred
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(target).use { output ->
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                totalBytes += count
                                require(totalBytes <= MAX_EXTRACTED_BYTES) {
                                    "حجم APKهای داخل آرشیو از حد مجاز ۱٫۵ گیگابایت بیشتر است."
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                    if (target.length() > 0) extracted += target else target.delete()
                }
            }
        } finally {
            archive.delete()
        }
        return extracted
    }

    companion object {
        private const val MAX_EXTRACTED_BYTES = 1536L * 1024L * 1024L
    }
}
