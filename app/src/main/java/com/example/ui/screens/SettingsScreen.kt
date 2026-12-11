package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.StorageStats
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.ui.components.MonoMetaText
import com.example.ui.components.ZanellFormatters

private data class AutoLockOption(val seconds: Int, val label: String)

private val AUTO_LOCK_OPTIONS = listOf(
    AutoLockOption(30, "30 detik"),
    AutoLockOption(60, "1 menit"),
    AutoLockOption(180, "3 menit"),
    AutoLockOption(300, "5 menit"),
    AutoLockOption(0, "Pindah tab saja")
)

@Composable
fun SettingsScreen(
    settings: UserSettings,
    storageStats: StorageStats,
    hasSampleData: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onUpdatePin: (currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSetAutoLockSeconds: (Int) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onExportJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onClearSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var apiKeyInput by remember { mutableStateOf(settings.geminiApiKey) }
    var showApiKey by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showClearSampleConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(settings.geminiApiKey) {
        apiKeyInput = settings.geminiApiKey
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Pengaturan & Backup", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Atur tema, keamanan brankas, kunci AI pribadi, dan cadangan data lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Tema Tampilan
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Palette,
                title = "Tema Tampilan"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. Keamanan Brankas (PIN & Auto-Lock)
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.LockReset,
                title = "Keamanan Brankas Pribadi"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("PIN Brankas (4–6 digit)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (settings.isDefaultPin) {
                                    "Masih memakai PIN awal (123456). Disarankan segera diganti."
                                } else {
                                    "PIN pribadi aktif & tersimpan dalam bentuk hash aman."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (settings.isDefaultPin) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { showChangePinDialog = true },
                            modifier = Modifier.testTag("settings_change_pin_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Ganti PIN")
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text("Waktu Kunci Otomatis (Auto-Lock)", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AUTO_LOCK_OPTIONS.forEach { option ->
                                FilterChip(
                                    selected = settings.autoLockSeconds == option.seconds,
                                    onClick = { onSetAutoLockSeconds(option.seconds) },
                                    label = { Text(option.label) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Gemini API Key Pribadi
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.AutoAwesome,
                title = "Gemini API Key Pribadi"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Status Asisten AI", style = MaterialTheme.typography.titleSmall)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (settings.hasGeminiApiKey) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.hasGeminiApiKey) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = if (settings.hasGeminiApiKey) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (settings.hasGeminiApiKey) "Aktif" else "Belum Diatur",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (settings.hasGeminiApiKey) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    if (!settings.hasGeminiApiKey) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                        ) {
                            Text(
                                text = "API Key belum diisi. Isi Gemini API Key pribadi Anda di bawah untuk mengaktifkan Rangkum Catatan, Pecah Tugas Besar, dan Ekstrak Teks Gambar. Kunci hanya disimpan lokal di perangkat ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Masukkan Gemini API Key") },
                        placeholder = { Text("AIza...") },
                        leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showApiKey = !showApiKey }) {
                                Icon(
                                    imageVector = if (showApiKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showApiKey) "Sembunyikan API key" else "Tampilkan API key"
                                )
                            }
                        },
                        visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_key_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSaveGeminiApiKey(apiKeyInput) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_api_key_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Simpan API Key")
                        }
                        if (settings.hasGeminiApiKey) {
                            OutlinedButton(
                                onClick = {
                                    apiKeyInput = ""
                                    onSaveGeminiApiKey("")
                                },
                                modifier = Modifier.testTag("settings_clear_api_key_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Hapus")
                            }
                        }
                    }
                }
            }
        }

        // 4. Export & Import Backup JSON
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Download,
                title = "Backup & Pulihkan Data (.json)"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MonoMetaText(
                        text = "Backup terakhir: ${ZanellFormatters.formatDateTime(settings.lastBackupTimestamp)}"
                    )
                    Text(
                        text = "Export menyimpan seluruh tugas kuliah, catatan rahasia, dan foto brankas ke satu file .json agar aman dipindahkan atau dipulihkan kapan saja.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportJsonClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_export_json_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        FilledTonalButton(
                            onClick = onImportJsonClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_import_json_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }
                }
            }
        }

        // 5. Penyimpanan Lokal & Bersihkan Data Contoh
        item {
            SettingsSectionCard(
                icon = Icons.Rounded.Storage,
                title = "Penyimpanan & Data Awal"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val budgetBytes = 50L * 1024L * 1024L // 50 MB visual scale reference
                    val fraction = (storageStats.totalBytes.toFloat() / budgetBytes.toFloat()).coerceIn(0.02f, 1f)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Penyimpanan Terpakai", style = MaterialTheme.typography.titleSmall)
                        MonoMetaText(
                            text = ZanellFormatters.formatBytes(storageStats.totalBytes),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MonoMetaText(text = "Database: ${ZanellFormatters.formatBytes(storageStats.databaseBytes)}")
                        MonoMetaText(text = "Foto Brankas (${storageStats.photoCount}): ${ZanellFormatters.formatBytes(storageStats.vaultPhotosBytes)}")
                    }

                    Spacer(Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = { showClearSampleConfirm = true },
                        enabled = hasSampleData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_clear_sample_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (hasSampleData) "Bersihkan Data Contoh (Mulai dari Kosong)"
                            else "Data Contoh Sudah Dibersihkan"
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onSubmit = { currentPin, newPin, onFeedback ->
                onUpdatePin(currentPin, newPin) { ok, msg ->
                    onFeedback(ok, msg)
                    if (ok) showChangePinDialog = false
                }
            }
        )
    }

    if (showClearSampleConfirm) {
        AlertDialog(
            onDismissRequest = { showClearSampleConfirm = false },
            title = { Text("Bersihkan Data Contoh?") },
            text = {
                Text("Semua tugas, catatan rahasia, dan foto contoh bawaan Zanell akan dihapus. Data yang Anda buat sendiri tetap aman.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearSampleData()
                        showClearSampleConfirm = false
                    },
                    modifier = Modifier.testTag("confirm_clear_sample_button")
                ) {
                    Text("Bersihkan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearSampleConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSubmit: (currentPin: String, newPin: String, onFeedback: (Boolean, String) -> Unit) -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ganti PIN Brankas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) currentPin = it },
                    label = { Text("PIN Saat Ini") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_current_input")
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("PIN Baru (4–6 angka)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_new_input")
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Ulangi PIN Baru") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_pin_confirm_input")
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        newPin.length !in 4..6 -> errorMsg = "PIN baru harus 4 sampai 6 angka."
                        newPin != confirmPin -> errorMsg = "Konfirmasi PIN baru tidak cocok."
                        else -> {
                            errorMsg = null
                            onSubmit(currentPin, newPin) { ok, msg ->
                                if (!ok) errorMsg = msg
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("change_pin_confirm_button")
            ) {
                Text("Simpan PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}
