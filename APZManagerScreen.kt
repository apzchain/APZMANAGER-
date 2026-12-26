package com.apz.manager.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apz.manager.domain.RiskAnalyzer
import com.apz.manager.installer.InstallPreparation
import com.apz.manager.installer.PackageInstallManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun APZManagerScreen(vm: AppViewModel = koinViewModel()) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val installer = remember { PackageInstallManager(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var language by remember { mutableStateOf("فارسی") }
    var pendingUninstall by remember { mutableStateOf<com.apz.manager.domain.InstalledApp?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val isFa = language == "فارسی"
    var showBackup by remember { mutableStateOf(false) }
    var showCleaner by remember { mutableStateOf(false) }
    if (showBackup) {
        Scaffold(topBar = {
            TopAppBar(title = { Text("APZ Backup & Restore") },
                navigationIcon = { TextButton(onClick = { showBackup = false }) { Text("Back") } })
        }) { inner -> Box(Modifier.padding(inner)) { BackupScreen() } }
        return
    }
    if (showCleaner) {
        CleanerScreen(onBack = { showCleaner = false })
        return
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val name = queryDisplayName(context, uri)
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        installer.prepareAndCommit(uri, name)
                    }
                    notice = when (result) {
                        InstallPreparation.PermissionRequired -> {
                            installer.openUnknownSourcesSettings()
                            if (isFa) "اجازه نصب از این منبع را فعال کنید و دوباره فایل را انتخاب کنید."
                            else "Allow installs from this source, then select the file again."
                        }
                        is InstallPreparation.Ready -> if (isFa)
                            "درخواست نصب به Android ارسال شد؛ تأیید نهایی با شماست."
                        else "Install request sent to Android; user confirmation is required."
                    }
                } catch (e: Exception) {
                    notice = e.localizedMessage ?: "Install preparation failed"
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APZ Manager | مدیر APZ") },
                actions = {
                    TextButton(onClick = { language = if (isFa) "English" else "فارسی" }) { Text(language) }
                    IconButton(onClick = vm::refresh) { Icon(Icons.Default.Refresh, contentDescription = "Refresh") }
                }
            )
        },
        snackbarHost = {
            SnackbarHost(hostState = remember { SnackbarHostState() })
        }
    ) { padding ->
        Column(Modifier.padding(padding).padding(horizontal = 16.dp)) {
            Text(
                if (isFa) "مدیریت برنامه‌ها، نصب امن و ممیزی مجوزها"
                else "App management, system-approved installation and permission audit",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showBackup = true }, modifier = Modifier.weight(1f)) {
                    Text(if (isFa) "پشتیبان‌گیری" else "Backup")
                }
                Button(onClick = { filePicker.launch(arrayOf("application/vnd.android.package-archive", "application/octet-stream", "application/zip")) },
                    modifier = Modifier.weight(1f)) {
                    Text(if (isFa) "نصب APK / XAPK" else "Install APK / XAPK")
                }
                OutlinedButton(onClick = vm::refresh) {
                    Text(if (isFa) "بازخوانی" else "Refresh")
                }
            }
            OutlinedButton(
                onClick = { showCleaner = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (isFa) "امنیت و پاک‌سازی فایل‌ها" else "Security & File Cleaner") }
            Text(
                if (isFa) "نصب از طریق PackageInstaller اندروید انجام می‌شود و نیازمند تأیید کاربر است. برای XAPK، فایل‌های APK نصب می‌شوند؛ OBB در این نسخه منتقل نمی‌شود."
                else "Android PackageInstaller performs installation and requires user approval. XAPK APK parts are installed; OBB is not copied in this version.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.query, onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (isFa) "جستجوی برنامه یا بسته" else "Search apps or packages") },
                singleLine = true
            )
            Spacer(Modifier.height(8.dp))
            Text("${state.apps.size} ${if (isFa) "برنامه قابل مشاهده" else "visible apps"}")
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.apps.filter {
                    it.label.contains(state.query, true) || it.packageName.contains(state.query, true)
                }, key = { it.packageName }) { app ->
                    val risk = RiskAnalyzer.score(app)
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(app.label, style = MaterialTheme.typography.titleMedium)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                AssistChip(onClick = {}, label = { Text(if (app.isSystem) "System" else "User app") })
                                AssistChip(onClick = {}, label = { Text("Risk ${risk.score}/100 · ${risk.level}") })
                            }
                            Text("${app.permissions.size} permissions", style = MaterialTheme.typography.bodySmall)
                            if (!app.isSystem) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = { pendingUninstall = app },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (isFa) "حذف با تأیید اندروید" else "Uninstall (system confirmation)") }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingUninstall?.let { app ->
        AlertDialog(
            onDismissRequest = { pendingUninstall = null },
            title = { Text(if (isFa) "تأیید حذف برنامه" else "Confirm uninstall") },
            text = {
                Text(
                    if (isFa) "درخواست حذف «${app.label}» به صفحه سیستمی اندروید ارسال می‌شود. حذف فقط پس از تأیید شما انجام خواهد شد."
                    else "Android will show its system uninstall screen for ${app.label}. Nothing is removed until you confirm."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val packageUri = Uri.parse("package:${app.packageName}")
                    val intent = Intent(Intent.ACTION_DELETE, packageUri)
                    try {
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        notice = if (isFa) "صفحه حذف برای این برنامه در دسترس نیست." else "Uninstall screen is unavailable."
                    }
                    pendingUninstall = null
                }) { Text(if (isFa) "ادامه" else "Continue") }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstall = null }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = { notice = null },
            title = { Text(if (isFa) "وضعیت عملیات" else "Operation status") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { notice = null }) { Text("OK") }
            }
        )
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    val cursor = context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
    cursor?.use {
        if (it.moveToFirst()) {
            val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (index >= 0) return it.getString(index) ?: "selected.apk"
        }
    }
    return uri.lastPathSegment ?: "selected.apk"
}
