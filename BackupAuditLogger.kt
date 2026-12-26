package com.apz.manager.backup

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BackupAuditLogger(context: Context) {
    private val file = File(context.getExternalFilesDir(null) ?: context.filesDir, "APZBackups/operation-log.txt")
    @Synchronized
    fun log(action: String, packageName: String, status: String, detail: String = "") {
        file.parentFile?.mkdirs()
        val time = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US).format(Date())
        file.appendText("$time | $action | $packageName | $status | ${detail.replace('\n', ' ').take(400)}\n")
    }
    fun recent(): List<String> = if (file.exists()) file.readLines().takeLast(100) else emptyList()
}
