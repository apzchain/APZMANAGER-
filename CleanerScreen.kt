package com.apz.manager.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import com.apz.manager.cleaner.CleanerEntry
import com.apz.manager.cleaner.SafCleanerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { SafCleanerEngine(context.applicationContext) }
    var selectedTree by remember { mutableStateOf<Uri?>(null) }
    var entries by remember { mutableStateOf<List<CleanerEntry>>(emptyList()) }
    var selected by remember { mutableStateOf<Set<Uri>>(emptySet()) }
    var status by remember { mutableStateOf("ابتدا یک پوشه را با انتخاب‌گر رسمی Android انتخاب کنید.") }
    var busy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            selectedTree = uri
            busy = true
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) { engine.scan(uri) }
                    entries = result.entries
                    selected = result.entries.filter { it.suggested }.map { it.uri }.toSet()
                    status = "تعداد فایل‌های بررسی‌شده: ${result.scannedFiles}" +
                        if (result.truncated) " (به سقف اسکن رسید؛ برای ایمنی محدود شد)" else ""
                } catch (e: Exception) {
                    status = e.localizedMessage ?: "خطا در بررسی پوشه"
                    entries = emptyList()
                } finally { busy = false }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APZ Security & Cleaner") },
                navigationIcon = { TextButton(onClick = onBack) { Text("بازگشت") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("پاک‌سازی فقط در پوشه‌ای انجام می‌شود که خودتان انتخاب می‌کنید. هیچ فایلی بدون انتخاب و تأیید شما حذف نمی‌شود.")
            Button(
                onClick = { folderPicker.launch(null) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("انتخاب پوشه و اسکن") }
            selectedTree?.let { uri ->
                Text(
                    "پوشه: ${DocumentFile.fromTreeUri(context, uri)?.name ?: uri.lastPathSegment}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(status, style = MaterialTheme.typography.bodySmall)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("فایل‌ها: ${entries.size}")
                Text("انتخاب‌شده: ${selected.size}")
            }
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items(entries, key = { it.uri.toString() }) { entry ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(
                            checked = entry.uri in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + entry.uri else selected - entry.uri
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${entry.sizeBytes} bytes" + if (entry.suggested) " · پیشنهاد پاک‌سازی" else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
            Button(
                onClick = { confirmDelete = true },
                enabled = selected.isNotEmpty() && !busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text("حذف فایل‌های انتخاب‌شده (${selected.size})") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("تأیید نهایی حذف") },
            text = { Text("فقط ${selected.size} فایل انتخاب‌شده حذف می‌شوند. این عملیات ممکن است قابل بازگشت نباشد.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    val targets = entries.filter { it.uri in selected }
                    busy = true
                    scope.launch {
                        try {
                            val count = withContext(Dispatchers.IO) { engine.deleteSelected(targets) }
                            status = "$count فایل حذف شد."
                            selectedTree?.let { tree ->
                                val result = withContext(Dispatchers.IO) { engine.scan(tree) }
                                entries = result.entries
                                selected = emptySet()
                            }
                        } catch (e: Exception) {
                            status = e.localizedMessage ?: "خطا هنگام حذف"
                        } finally { busy = false }
                    }
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("انصراف") }
            }
        )
    }
}
