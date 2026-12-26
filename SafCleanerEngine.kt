package com.apz.manager.cleaner

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

data class CleanerEntry(
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val suggested: Boolean
)

data class CleanerScanResult(
    val entries: List<CleanerEntry>,
    val scannedFiles: Int,
    val truncated: Boolean
)

/**
 * SAF-only cleaner. It never accesses private app data or Android/obb directly.
 * A user-selected tree is scanned and every deletion is an explicit user action.
 */
class SafCleanerEngine(private val context: Context) {
    fun scan(treeUri: Uri, maxFiles: Int = 2000, maxDepth: Int = 8): CleanerScanResult {
        require(maxFiles in 1..10000)
        require(maxDepth in 1..16)
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: throw IllegalArgumentException("پوشه انتخاب‌شده قابل دسترسی نیست.")
        require(root.isDirectory) { "مسیر انتخاب‌شده پوشه نیست." }

        val found = mutableListOf<CleanerEntry>()
        var count = 0
        var truncated = false

        fun visit(dir: DocumentFile, depth: Int) {
            if (depth > maxDepth || truncated) return
            val children = dir.listFiles()
            for (child in children) {
                if (truncated) break
                if (child.isDirectory) {
                    visit(child, depth + 1)
                } else if (child.isFile) {
                    count++
                    if (count > maxFiles) {
                        truncated = true
                        break
                    }
                    val name = child.name ?: "unnamed"
                    val lower = name.lowercase()
                    val suggested = lower.endsWith(".tmp") ||
                        lower.endsWith(".log") ||
                        lower.endsWith(".bak") ||
                        lower.endsWith(".cache") ||
                        lower.contains("thumbnail") ||
                        lower.startsWith("cache_")
                    found += CleanerEntry(
                        uri = child.uri,
                        name = name,
                        sizeBytes = child.length().coerceAtLeast(0L),
                        suggested = suggested
                    )
                }
            }
        }
        visit(root, 0)
        return CleanerScanResult(found, count.coerceAtMost(maxFiles), truncated)
    }

    /** Returns the number of files successfully deleted. */
    fun deleteSelected(entries: List<CleanerEntry>): Int {
        var deleted = 0
        entries.distinctBy { it.uri }.forEach { entry ->
            val document = DocumentFile.fromSingleUri(context, entry.uri)
            if (document?.exists() == true && document.delete()) deleted++
        }
        return deleted
    }
}
