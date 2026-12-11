package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskStatus
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusDoneContainerDark
import com.example.ui.theme.StatusDoneContainerLight
import com.example.ui.theme.StatusDoneDark
import com.example.ui.theme.StatusDoneLight
import com.example.ui.theme.StatusPendingContainerDark
import com.example.ui.theme.StatusPendingContainerLight
import com.example.ui.theme.StatusPendingDark
import com.example.ui.theme.StatusPendingLight
import com.example.ui.theme.StatusProgressContainerDark
import com.example.ui.theme.StatusProgressContainerLight
import com.example.ui.theme.StatusProgressDark
import com.example.ui.theme.StatusProgressLight
import com.example.ui.viewmodel.AiPanelState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object ZanellFormatters {
    private val indonesianLocale = Locale("id", "ID")

    fun formatDate(millis: Long?): String {
        if (millis == null || millis <= 0L) return "Tanpa tenggat"
        return SimpleDateFormat("dd MMM yyyy", indonesianLocale).format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "Belum pernah backup"
        return SimpleDateFormat("dd MMM yyyy, HH:mm", indonesianLocale).format(Date(millis))
    }

    fun formatRelativeDeadline(millis: Long?): String {
        if (millis == null) return "Fleksibel"
        val diffDays = TimeUnit.MILLISECONDS.toDays(millis - System.currentTimeMillis())
        return when {
            diffDays < -1 -> "Terlewat ${abs(diffDays)} hari"
            diffDays == -1L -> "Terlewat 1 hari"
            diffDays == 0L -> "Hari ini"
            diffDays == 1L -> "Besok"
            diffDays in 2..7 -> "$diffDays hari lagi"
            else -> formatDate(millis)
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    fun maskIfPrivate(text: String, privacyMode: Boolean, placeholder: String = "••••"): String {
        return if (privacyMode) placeholder else text
    }
}

@Composable
fun TaskStatusBadge(
    status: TaskStatus,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.2f
    val (bg, fg) = when (status) {
        TaskStatus.SELESAI -> if (isDark) StatusDoneContainerDark to StatusDoneDark else StatusDoneContainerLight to StatusDoneLight
        TaskStatus.PROSES -> if (isDark) StatusProgressContainerDark to StatusProgressDark else StatusProgressContainerLight to StatusProgressLight
        TaskStatus.BELUM_MULAI -> if (isDark) StatusPendingContainerDark to StatusPendingDark else StatusPendingContainerLight to StatusPendingLight
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun TagPill(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = "#$label",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun AiResultDialog(
    aiState: AiPanelState,
    onDismiss: () -> Unit,
    onGoToSettings: () -> Unit,
    onInsertResult: ((String) -> Unit)? = null,
    onCopied: () -> Unit
) {
    if (!aiState.isLoading && aiState.content.isEmpty() && aiState.error == null && !aiState.missingApiKey) {
        return
    }
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = { if (!aiState.isLoading) onDismiss() },
        icon = {
            Icon(
                imageVector = if (aiState.missingApiKey) Icons.Rounded.Key else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (aiState.missingApiKey) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = aiState.title.ifEmpty { "Asisten AI Zanell" },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            when {
                aiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(34.dp))
                        Text(
                            text = "Memproses permintaan dengan Gemini AI...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                aiState.missingApiKey -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Fitur AI membutuhkan Gemini API Key pribadi Anda yang tersimpan lokal di perangkat ini.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Silakan buka menu Pengaturan & Backup, lalu masukkan Gemini API Key Anda agar fitur Rangkum Catatan, Pecah Tugas Besar, dan Ekstrak Teks Gambar bisa digunakan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                aiState.error != null -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = aiState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = aiState.content,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        if (onInsertResult != null) {
                            OutlinedButton(
                                onClick = {
                                    onInsertResult(aiState.content)
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_insert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Sisipkan ke Catatan Tugas")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                aiState.missingApiKey -> {
                    Button(
                        onClick = onGoToSettings,
                        modifier = Modifier.testTag("ai_go_settings_button")
                    ) {
                        Text("Atur API Key")
                    }
                }
                !aiState.isLoading && aiState.content.isNotEmpty() -> {
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(aiState.content))
                            onCopied()
                        },
                        modifier = Modifier.testTag("ai_copy_result_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Salin Hasil")
                    }
                }
                else -> {
                    TextButton(onClick = onDismiss) { Text("Tutup") }
                }
            }
        },
        dismissButton = {
            if (!aiState.isLoading && (aiState.missingApiKey || aiState.content.isNotEmpty())) {
                TextButton(onClick = onDismiss) { Text("Tutup") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZanellDatePickerModal(
    initialMillis: Long?,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialMillis ?: System.currentTimeMillis()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                onDateSelected(state.selectedDateMillis)
                onDismiss()
            }) {
                Text("Pilih")
            }
        },
        dismissButton = {
            Row {
                if (initialMillis != null) {
                    TextButton(onClick = {
                        onDateSelected(null)
                        onDismiss()
                    }) {
                        Text("Hapus Tanggal")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Batal")
                }
            }
        }
    ) {
        DatePicker(state = state)
    }
}

@Composable
fun MonoMetaText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
        color = color,
        modifier = modifier
    )
}
