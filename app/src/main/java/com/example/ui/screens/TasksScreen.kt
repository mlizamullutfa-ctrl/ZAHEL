package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.ui.components.MonoMetaText
import com.example.ui.components.TagPill
import com.example.ui.components.TaskStatusBadge
import com.example.ui.components.ZanellFormatters

private enum class TaskViewMode { LIST, KANBAN }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(
    tasks: List<TaskEntity>,
    privacyMode: Boolean,
    hasGeminiKey: Boolean,
    openNewTaskTrigger: Boolean,
    pendingAiNoteInsert: String?,
    onConsumeNewTaskTrigger: () -> Unit,
    onConsumeAiNoteInsert: () -> Unit,
    onSaveTask: (TaskEntity) -> Unit,
    onUpdateStatus: (TaskEntity, TaskStatus) -> Unit,
    onDuplicateTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onRunSummarize: (title: String, course: String, notes: String) -> Unit,
    onRunBreakDown: (title: String, course: String, tags: String, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showArchiveTab by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf(TaskViewMode.LIST) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSemester by remember { mutableStateOf("Semua") }
    var selectedCourse by remember { mutableStateOf("Semua") }
    var selectedStatus by remember { mutableStateOf<TaskStatus?>(null) }

    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var deletingTask by remember { mutableStateOf<TaskEntity?>(null) }

    LaunchedEffect(openNewTaskTrigger) {
        if (openNewTaskTrigger) {
            editingTask = null
            showEditorSheet = true
            onConsumeNewTaskTrigger()
        }
    }

    val tabTasks = remember(tasks, showArchiveTab) {
        tasks.filter { it.isArchived == showArchiveTab }
    }

    val availableSemesters = remember(tabTasks) {
        listOf("Semua") + tabTasks.map { it.semester }.filter { it.isNotBlank() }.distinct().sortedDescending()
    }
    val availableCourses = remember(tabTasks) {
        listOf("Semua") + tabTasks.map { it.course }.filter { it.isNotBlank() }.distinct().sorted()
    }

    LaunchedEffect(showArchiveTab) {
        selectedSemester = "Semua"
        selectedCourse = "Semua"
        selectedStatus = null
    }

    val filteredTasks = remember(tabTasks, searchQuery, selectedSemester, selectedCourse, selectedStatus) {
        val q = searchQuery.trim().lowercase()
        tabTasks.filter { task ->
            val matchQuery = q.isEmpty() ||
                task.title.lowercase().contains(q) ||
                task.course.lowercase().contains(q) ||
                task.tags.lowercase().contains(q) ||
                task.notes.lowercase().contains(q)
            val matchSemester = selectedSemester == "Semua" || task.semester == selectedSemester
            val matchCourse = selectedCourse == "Semua" || task.course == selectedCourse
            val matchStatus = selectedStatus == null || task.taskStatus == selectedStatus
            matchQuery && matchSemester && matchCourse && matchStatus
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + View Mode Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Tugas Kuliah", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = ZanellFormatters.maskIfPrivate(
                            "${filteredTasks.size} tugas ditampilkan",
                            privacyMode,
                            "•• tugas ditampilkan"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = viewMode == TaskViewMode.LIST,
                        onClick = { viewMode = TaskViewMode.LIST },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("tasks_view_list_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ViewList,
                            contentDescription = "Tampilan Daftar",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    SegmentedButton(
                        selected = viewMode == TaskViewMode.KANBAN,
                        onClick = { viewMode = TaskViewMode.KANBAN },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("tasks_view_kanban_button")
                    ) {
                        Icon(
                            Icons.Rounded.ViewKanban,
                            contentDescription = "Tampilan Kanban",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Tabs: Aktif vs Arsip Semester Lalu
            TabRow(selectedTabIndex = if (showArchiveTab) 1 else 0) {
                Tab(
                    selected = !showArchiveTab,
                    onClick = { showArchiveTab = false },
                    text = { Text("Tugas Aktif") },
                    modifier = Modifier.testTag("tasks_tab_active")
                )
                Tab(
                    selected = showArchiveTab,
                    onClick = { showArchiveTab = true },
                    text = { Text("Arsip Semester Lalu") },
                    modifier = Modifier.testTag("tasks_tab_archive")
                )
            }

            // Search & Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari judul, mata kuliah, tagar, catatan...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Hapus pencarian")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input")
                )

                // Status & Semester Filter Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("Semua Status") }
                    )
                    TaskStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = if (selectedStatus == st) null else st },
                            label = { Text(st.label) }
                        )
                    }
                }

                // Semester & Mata Kuliah Filter Row
                if (availableSemesters.size > 2 || availableCourses.size > 2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSemesters.filter { it != "Semua" }.forEach { sem ->
                            FilterChip(
                                selected = selectedSemester == sem,
                                onClick = {
                                    selectedSemester = if (selectedSemester == sem) "Semua" else sem
                                },
                                label = { Text(sem) }
                            )
                        }
                        availableCourses.filter { it != "Semua" }.forEach { crs ->
                            FilterChip(
                                selected = selectedCourse == crs,
                                onClick = {
                                    selectedCourse = if (selectedCourse == crs) "Semua" else crs
                                },
                                label = { Text(crs) }
                            )
                        }
                    }
                }
            }

            // Content: Empty, List, or Kanban
            if (filteredTasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    OutlinedCard(shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = if (showArchiveTab) "Belum ada arsip semester lalu" else "Belum ada tugas yang cocok",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Tambahkan tugas baru atau sesuaikan kata kunci dan filter yang dipilih.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (viewMode == TaskViewMode.LIST) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredTasks, key = { it.id }) { task ->
                        TaskListCard(
                            task = task,
                            privacyMode = privacyMode,
                            onEdit = {
                                editingTask = task
                                showEditorSheet = true
                            },
                            onDuplicate = { onDuplicateTask(task) },
                            onDelete = { deletingTask = task },
                            onCycleStatus = {
                                val next = when (task.taskStatus) {
                                    TaskStatus.BELUM_MULAI -> TaskStatus.PROSES
                                    TaskStatus.PROSES -> TaskStatus.SELESAI
                                    TaskStatus.SELESAI -> TaskStatus.BELUM_MULAI
                                }
                                onUpdateStatus(task, next)
                            }
                        )
                    }
                }
            } else {
                // Kanban Horizontal Board
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 84.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TaskStatus.entries.forEach { columnStatus ->
                        val colTasks = filteredTasks.filter { it.taskStatus == columnStatus }
                        KanbanColumn(
                            status = columnStatus,
                            tasks = colTasks,
                            privacyMode = privacyMode,
                            onEdit = {
                                editingTask = it
                                showEditorSheet = true
                            },
                            onMoveStatus = { task, newStatus -> onUpdateStatus(task, newStatus) },
                            onDuplicate = onDuplicateTask
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingTask = null
                showEditorSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("tasks_add_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Tambah tugas kuliah baru")
        }
    }

    if (showEditorSheet) {
        TaskEditorSheet(
            existingTask = editingTask,
            hasGeminiKey = hasGeminiKey,
            pendingAiNoteInsert = pendingAiNoteInsert,
            onConsumeAiNoteInsert = onConsumeAiNoteInsert,
            onDismiss = { showEditorSheet = false },
            onSave = onSaveTask,
            onDelete = { deletingTask = it },
            onRunSummarize = onRunSummarize,
            onRunBreakDown = onRunBreakDown
        )
    }

    deletingTask?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingTask = null },
            title = { Text("Hapus Tugas?") },
            text = { Text("Tugas \"${target.title}\" akan dihapus permanen dari perangkat.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTask(target)
                        deletingTask = null
                    },
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text("Hapus")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTask = null }) { Text("Batal") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskListCard(
    task: TaskEntity,
    privacyMode: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onCycleStatus: () -> Unit
) {
    Card(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ZanellFormatters.maskIfPrivate(task.title, privacyMode, "Judul Tugas Disamarkan"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = ZanellFormatters.maskIfPrivate(
                            "${task.course} • ${task.semester}",
                            privacyMode,
                            "Mata Kuliah • •••"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    onClick = onCycleStatus,
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    TaskStatusBadge(status = task.taskStatus)
                }
            }

            if (task.tagList.isNotEmpty() && !privacyMode) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    task.tagList.forEach { tag -> TagPill(label = tag) }
                }
            }

            if (task.notes.isNotBlank() && !privacyMode) {
                Text(
                    text = task.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if ((task.grade.isNotBlank() || task.lecturerFeedback.isNotBlank()) && !privacyMode) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Grade,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = buildString {
                                if (task.grade.isNotBlank()) append("Nilai: ${task.grade}")
                                if (task.grade.isNotBlank() && task.lecturerFeedback.isNotBlank()) append(" • ")
                                if (task.lecturerFeedback.isNotBlank()) append(task.lecturerFeedback)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoMetaText(
                    text = ZanellFormatters.maskIfPrivate(
                        "Tenggat: ${ZanellFormatters.formatDate(task.dueDateMillis)} (${ZanellFormatters.formatRelativeDeadline(task.dueDateMillis)})",
                        privacyMode,
                        "Tenggat: ••••••"
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.ContentCopy,
                            contentDescription = "Duplikat tugas",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Edit tugas",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus tugas",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KanbanColumn(
    status: TaskStatus,
    tasks: List<TaskEntity>,
    privacyMode: Boolean,
    onEdit: (TaskEntity) -> Unit,
    onMoveStatus: (TaskEntity, TaskStatus) -> Unit,
    onDuplicate: (TaskEntity) -> Unit
) {
    Surface(
        modifier = Modifier.width(276.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaskStatusBadge(status = status)
                MonoMetaText(
                    text = ZanellFormatters.maskIfPrivate("${tasks.size}", privacyMode, "•")
                )
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(tasks, key = { it.id }) { task ->
                    Card(
                        onClick = { onEdit(task) },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = ZanellFormatters.maskIfPrivate(task.title, privacyMode, "Tugas Disamarkan"),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ZanellFormatters.maskIfPrivate(task.course, privacyMode, "•••"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MonoMetaText(
                                text = ZanellFormatters.maskIfPrivate(
                                    ZanellFormatters.formatRelativeDeadline(task.dueDateMillis),
                                    privacyMode,
                                    "•••"
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val nextStatus = when (status) {
                                    TaskStatus.BELUM_MULAI -> TaskStatus.PROSES
                                    TaskStatus.PROSES -> TaskStatus.SELESAI
                                    TaskStatus.SELESAI -> TaskStatus.BELUM_MULAI
                                }
                                TextButton(
                                    onClick = { onMoveStatus(task, nextStatus) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "→ ${nextStatus.label}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                IconButton(
                                    onClick = { onDuplicate(task) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Duplikat",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
