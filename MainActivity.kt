package com.apz.manager

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.apz.manager.security.SecurityCleanerEngine
import com.apz.manager.security.CleanupCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var selectedTree by mutableStateOf<Uri?>(null)
    private val treePicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            selectedTree = uri
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CleanerScreen(
                    selectedTree = selectedTree,
                    onChooseFolder = { treePicker.launch(null) },
                    onScan = { uri -> scan(uri) },
                    onDelete = { uri, ids -> delete(uri, ids) }
                )
            }
        }
    }

    private suspend fun scan(uri: Uri): List<CleanupCandidate> = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(this@MainActivity, uri)
            ?: return@withContext emptyList()
        SecurityCleanerEngine(this@MainActivity).scan(root)
    }

    private suspend fun delete(uri: Uri, ids: Set<String>): Int = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(this@MainActivity, uri)
            ?: return@withContext 0
        SecurityCleanerEngine(this@MainActivity).deleteSelected(root, ids).deleted
    }
}

@Composable
private fun CleanerScreen(
    selectedTree: Uri?,
    onChooseFolder: () -> Unit,
    onScan: suspend (Uri) -> List<CleanupCandidate>,
    onDelete: suspend (Uri, Set<String>) -> Int
) {
    var candidates by remember { mutableStateOf(emptyList<CleanupCandidate>()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("برای شروع، پوشه‌ای را با انتخاب‌گر سیستم انتخاب کنید.") }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTree) {
        candidates = emptyList()
        selected = emptySet()
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("APZ Manager", style = MaterialTheme.typography.headlineMedium)
        Text("Security & Cleaner — SAF")
        Button(onClick = onChooseFolder, enabled = !busy) { Text("انتخاب پوشه") }
        Button(
            onClick = {
                val uri = selectedTree ?: return@Button
                busy = true
                kotlinx.coroutines.MainScope().launch {
                    try {
                        candidates = onScan(uri)
                        selected = emptySet()
                        status = "${candidates.size} مورد مشکوک برای بازبینی پیدا شد."
                    } catch (e: Exception) {
                        status = e.message ?: "خطا در اسکن"
                    } finally { busy = false }
                }
            },
            enabled = selectedTree != null && !busy
        ) { Text("اسکن پوشه") }

        Text(status)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        LazyColumn(Modifier.weight(1f, fill = true)) {
            items(candidates, key = { it.id }) { item ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Checkbox(
                        checked = item.id in selected,
                        onCheckedChange = { checked ->
                            selected = if (checked) selected + item.id else selected - item.id
                        }
                    )
                    Column {
                        Text(item.name, style = MaterialTheme.typography.bodyLarge)
                        Text("${item.reason} • ${item.sizeBytes} bytes", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Button(
            onClick = { confirmDelete = true },
            enabled = selected.isNotEmpty() && !busy
        ) { Text("حذف موارد انتخاب‌شده (${selected.size})") }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("تأیید حذف") },
            text = { Text("فقط ${selected.size} فایل انتخاب‌شده حذف می‌شوند. این عملیات قابل بازگشت نیست. ادامه می‌دهید؟") },
            confirmButton = {
                TextButton(onClick = {
                    val uri = selectedTree
                    val ids = selected
                    confirmDelete = false
                    if (uri != null) {
                        busy = true
                        kotlinx.coroutines.MainScope().launch {
                            try {
                                val count = onDelete(uri, ids)
                                status = "$count فایل حذف شد."
                                candidates = onScan(uri)
                                selected = emptySet()
                            } catch (e: Exception) {
                                status = e.message ?: "خطا در حذف"
                            } finally { busy = false }
                        }
                    }
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("انصراف") } }
        )
    }
}
