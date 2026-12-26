package com.apz.manager.security

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import java.util.Locale

data class CleanupCandidate(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val reason: String
)

data class DeleteSummary(val deleted: Int, val failed: Int)

class SecurityCleanerEngine(
    private val context: Context,
    private val maxFiles: Int = 2000,
    private val maxDepth: Int = 8
) {
    private val patterns = listOf(".tmp", ".temp", ".log", ".bak", ".cache", "thumb")

    fun scan(root: DocumentFile): List<CleanupCandidate> {
        val found = mutableListOf<CleanupCandidate>()
        fun walk(dir: DocumentFile, depth: Int) {
            if (depth > maxDepth || found.size >= maxFiles) return
            val children = try { dir.listFiles() } catch (_: SecurityException) { emptyArray() }
            for (file in children) {
                if (found.size >= maxFiles) break
                if (file.isDirectory) {
                    walk(file, depth + 1)
                } else if (file.isFile) {
                    val name = file.name ?: continue
                    val lower = name.lowercase(Locale.ROOT)
                    val reason = when {
                        lower.endsWith(".tmp") || lower.endsWith(".temp") -> "Temporary file"
                        lower.endsWith(".log") -> "Log file"
                        lower.endsWith(".bak") -> "Backup candidate"
                        lower.endsWith(".cache") || lower.startsWith("cache_") -> "Cache candidate"
                        lower.contains("thumb") -> "Thumbnail candidate"
                        else -> null
                    }
                    if (reason != null) {
                        found += CleanupCandidate(
                            id = file.uri.toString(),
                            name = name,
                            sizeBytes = file.length(),
                            reason = reason
                        )
                    }
                }
            }
        }
        walk(root, 0)
        return found
    }

    fun deleteSelected(root: DocumentFile, selectedIds: Set<String>): DeleteSummary {
        var deleted = 0
        var failed = 0
        fun walk(dir: DocumentFile) {
            val children = try { dir.listFiles() } catch (_: SecurityException) { emptyArray() }
            for (file in children) {
                if (file.isDirectory) walk(file)
                else if (file.uri.toString() in selectedIds) {
                    if (file.delete()) deleted++ else failed++
                }
            }
        }
        walk(root)
        return DeleteSummary(deleted, failed)
    }
}
