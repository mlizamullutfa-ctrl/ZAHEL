package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.ui.components.ZanellDatePickerModal
import com.example.ui.components.ZanellFormatters
import java.util.UUID

private val PRESET_TAGS = listOf("Ujian", "Revisi", "Kelompok", "Skripsi", "Presentasi", "Laporan")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TaskEditorSheet(
    existingTask: TaskEntity?,
    hasGeminiKey: Boolean,
    pendingAiNoteInsert: String?,
    onConsumeAiNoteInsert: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: ((TaskEntity) -> Unit)?,
    onRunSummarize: (title: String, course: String, notes: String) -> Unit,
    onRunBreakDown: (title: String, course: String, tags: String, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingTask?.id) { mutableStateOf(existingTask?.title ?: "") }
    var course by remember(existingTask?.id) { mutableStateOf(existingTask?.course ?: "") }
    var semester by remember(existingTask?.id) { mutableStateOf(existingTask?.semester ?: "Semester 6") }
    var dueDateMillis by remember(existingTask?.id) { mutableStateOf(existingTask?.dueDateMillis) }
    var status by remember(existingTask?.id) { mutableStateOf(existingTask?.taskStatus ?: TaskStatus.BELUM_MULAI) }
    var selectedTags by remember(existingTask?.id) {
        mutableStateOf(existingTask?.tagList?.toSet() ?: emptySet())
    }
    var customTagInput by remember { mutableStateOf("") }
    var notes by remember(existingTask?.id) { mutableStateOf(existingTask?.notes ?: "") }
    var grade by remember(existingTask?.id) { mutableStateOf(existingTask?.grade ?: "") }
    var lecturerFeedback by remember(existingTask?.id) { mutableStateOf(existingTask?.lecturerFeedback ?: "") }
    var isArchived by remember(existingTask?.id) { mutableStateOf(existingTask?.isArchived ?: false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    if (pendingAiNoteInsert != null) {
        notes = if (notes.isBlank()) {
            pendingAiNoteInsert
        } else {
            "$notes\n\n--- Hasil AI Zanell ---\n$pendingAiNoteInsert"
        }
        onConsumeAiNoteInsert()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTask == null) "Tugas Kuliah Baru" else "Edit Detail Tugas",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup form")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError && it.isNotBlank()) titleError = false
                },
                label = { Text("Judul Tugas *") },
                isError = titleError,
                supportingText = if (titleError) {
                    { Text("Judul tugas wajib diisi.") }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = course,
                    onValueChange = { course = it },
                    label = { Text("Mata Kuliah") },
                    placeholder = { Text("mis. Basis Data") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("task_course_input")
                )
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester") },
                    placeholder = { Text("Semester 6") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("task_semester_input")
                )
            }

            // Tenggat Waktu
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_due_date_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tenggat Waktu: ${ZanellFormatters.formatDate(dueDateMillis)}")
            }

            // Status
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Status Pengerjaan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("task_status_chip_${st.name.lowercase()}")
                        )
                    }
                }
            }

            // Tagar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tagar", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val allChoices = (PRESET_TAGS + selectedTags).distinct()
                    allChoices.forEach { tag ->
                        val isSelected = selectedTags.contains(tag)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text("#$tag") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customTagInput,
                        onValueChange = { customTagInput = it },
                        label = { Text("Tagar tambahan (opsional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val clean = customTagInput.trim().removePrefix("#")
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customTagInput = ""
                            }
                        }
                    ) {
                        Text("Tambah")
                    }
                }
            }

            // Catatan & Tautan
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan / Tautan Materi") },
                placeholder = { Text("Tulis catatan kuliah panjang, referensi, atau tautan tugas...") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_notes_input")
            )

            // AI Assistant Strip inside Task Form
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Asisten AI Tugas",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (!hasGeminiKey) {
                        Text(
                            text = "Gemini API Key belum diatur di Pengaturan. Ketuk tombol di bawah untuk panduan cepat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                onRunSummarize(
                                    title.ifBlank { "Tugas Kuliah" },
                                    course.ifBlank { "Umum" },
                                    notes
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_summarize_notes_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_summarize_notes), maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = {
                                onRunBreakDown(
                                    title,
                                    course,
                                    selectedTags.joinToString(", "),
                                    notes
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_breakdown_task_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.FormatListNumbered, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_break_down_task), maxLines = 1)
                        }
                    }
                }
            }

            HorizontalDivider()

            // Optional Grade & Lecturer Notes
            Text("Nilai & Catatan Dosen (Opsional)", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = grade,
                onValueChange = { grade = it },
                label = { Text("Nilai (mis. 92 / A)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lecturerFeedback,
                onValueChange = { lecturerFeedback = it },
                label = { Text("Catatan / Masukan Dosen") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            // Archive Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Arsipkan ke Semester Lalu", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Pindahkan tugas ke tab Arsip Semester Lalu agar daftar aktif tetap fokus.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isArchived,
                    onCheckedChange = { isArchived = it },
                    modifier = Modifier.testTag("task_archive_switch")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingTask != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(existingTask)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("task_delete_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Hapus tugas",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            titleError = true
                            return@Button
                        }
                        val saved = TaskEntity(
                            id = existingTask?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            course = course.trim().ifEmpty { "Umum" },
                            semester = semester.trim().ifEmpty { "Semester 6" },
                            isArchived = isArchived,
                            dueDateMillis = dueDateMillis,
                            status = status.name,
                            tags = selectedTags.joinToString(","),
                            notes = notes.trim(),
                            lecturerFeedback = lecturerFeedback.trim(),
                            grade = grade.trim(),
                            isSample = false,
                            createdAt = existingTask?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        onSave(saved)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("task_save_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (existingTask == null) "Simpan Tugas" else "Perbarui Tugas")
                }
            }
        }
    }

    if (showDatePicker) {
        ZanellDatePickerModal(
            initialMillis = dueDateMillis,
            onDateSelected = { dueDateMillis = it },
            onDismiss = { showDatePicker = false }
        )
    }
}
