package com.apz.manager.ui

import android.net.Uri\nimport androidx.activity.compose.rememberLauncherForActivityResult\nimport androidx.activity.result.contract.ActivityResultContracts\nimport androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apz.manager.backup.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinInject
import java.io.File

@Composable
fun BackupScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repo: BackupRepository = koinInject()
    val restore: BackupRestoreManager = koinInject()
    val logger: BackupAuditLogger = koinInject()
    var packageName by remember { mutableStateOf("") }
    var files by remember { mutableStateOf(repo.backups()) }
    var logs by remember { mutableStateOf(logger.recent()) }
    var message by remember { mutableStateOf<String?>(null) }
    var obbTreeUri by remember { mutableStateOf<Uri?>(null) }
    var pendingObbExport by remember { mutableStateOf<File?>(null) }
    val scope = rememberCoroutineScope()
    val obbSourcePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            obbTreeUri = uri
            message = "OBB source folder selected. Choose the app's OBB folder, not the entire storage root."
        }
    }
    val obbDestinationPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val backup = pendingObbExport
        if (uri != null && backup != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION or android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            scope.launch {
                try {
                    val count = withContext(Dispatchers.IO) { repo.exportObbToTree(backup, uri) }
                    logger.log("OBB_EXPORT", backup.name, "SUCCESS", "files=$count")
                    message = "Exported $count OBB file(s) to the selected folder."
                } catch (e: Exception) {
                    logger.log("OBB_EXPORT", backup.name, "FAILED", e.message.orEmpty())
                    message = e.localizedMessage ?: "OBB export failed"
                }
                logs = logger.recent()
            }
        }
        pendingObbExport = null
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("APZ Backup & Restore", style = MaterialTheme.typography.headlineSmall)
        Text("AES-256-GCM · Android Keystore · SHA-256")
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = packageName, onValueChange = { packageName = it },
            label = { Text("Package name") }, singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = { obbSourcePicker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (obbTreeUri == null) "Select optional OBB source folder" else "OBB folder selected")
        }
        Button(
            onClick = {
                scope.launch {
                    try {
                        val result = withContext(Dispatchers.IO) { repo.createBackup(packageName.trim(), obbTreeUri) }
                        logger.log("BACKUP", result.packageName, "SUCCESS",
                            "apk=${result.apkCount}; archiveSha256=${result.sha256}")
                        message = "Backup saved: ${result.file.name}\nArchive SHA-256: ${result.sha256}"
                        files = repo.backups()
                    } catch (e: Exception) {
                        logger.log("BACKUP", packageName, "FAILED", e.message.orEmpty())
                        message = e.localizedMessage ?: "Backup failed"
                    }
                    logs = logger.recent()
                }
            },
            enabled = packageName.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Create encrypted APK backup") }

        Spacer(Modifier.height(16.dp))
        Text("Backups", style = MaterialTheme.typography.titleMedium)
        LazyColumn(Modifier.weight(1f, fill = false)) {
            items(files, key = { it.name }) { file ->
                ListItem(
                    headlineContent = { Text(file.name) },
                    supportingContent = { Text("${file.length() / 1024} KB") },
                    trailingContent = {
                        Column {
                        TextButton(onClick = {
                            scope.launch {
                                try {
                                    val plain = withContext(Dispatchers.IO) { repo.decryptToCache(file) }
                                    val errors = withContext(Dispatchers.IO) { BackupIntegrity.verify(plain) }
                                    plain.delete()
                                    if (errors.isNotEmpty()) {
                                        logger.log("VERIFY", file.name, "FAILED", errors.joinToString())
                                        message = errors.joinToString("\n")
                                    } else {
                                        val result = withContext(Dispatchers.IO) { restore.restore(repo, file) }
                                        logger.log("RESTORE", file.name, "SUBMITTED", result.toString())
                                        message = "Integrity verified. Restore sent to Android. Confirm in system UI."
                                    }
                                } catch (e: Exception) {
                                    logger.log("RESTORE", file.name, "FAILED", e.message.orEmpty())
                                    message = e.localizedMessage ?: "Restore failed"
                                }
                                logs = logger.recent()
                            }
                        }) { Text("Verify / Restore") }
                        TextButton(onClick = {
                            pendingObbExport = file
                            obbDestinationPicker.launch(null)
                        }) { Text("Export OBB") }
                        }
                    }
                )
                HorizontalDivider()
            }
        }
        Text("Operation log", style = MaterialTheme.typography.titleSmall)
        logs.takeLast(5).forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("APZ Backup status") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } }
        )
    }
}
