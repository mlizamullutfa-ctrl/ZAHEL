package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.ui.components.MonoMetaText
import com.example.ui.components.TaskStatusBadge
import com.example.ui.components.ZanellFormatters
import java.util.Calendar

@Composable
fun HomeScreen(
    tasks: List<TaskEntity>,
    settings: UserSettings,
    onNewTaskClick: () -> Unit,
    onOpenVaultClick: () -> Unit,
    onTogglePrivacyMode: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onOpenTasksTab: () -> Unit,
    onOpenSettingsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTasks = remember(tasks) { tasks.filter { !it.isArchived } }
    val notStartedCount = remember(activeTasks) { activeTasks.count { it.taskStatus == TaskStatus.BELUM_MULAI } }
    val inProgressCount = remember(activeTasks) { activeTasks.count { it.taskStatus == TaskStatus.PROSES } }
    val doneCount = remember(activeTasks) { activeTasks.count { it.taskStatus == TaskStatus.SELESAI } }
    val pendingTasks = remember(activeTasks) {
        activeTasks
            .filter { it.taskStatus != TaskStatus.SELESAI }
            .sortedWith(compareBy<TaskEntity> { it.dueDateMillis == null }.thenBy { it.dueDateMillis ?: Long.MAX_VALUE })
    }
    val upcomingDeadlines = remember(pendingTasks) { pendingTasks.take(4) }

    val greetingLine = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..10 -> "Selamat pagi"
            in 11..14 -> "Selamat siang"
            in 15..18 -> "Selamat sore"
            else -> "Selamat malam"
        }
    }

    val isDarkActive = MaterialTheme.colorScheme.background.red < 0.2f

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Greeting Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_zanell_hero_1796991796678),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF0E2538).copy(alpha = 0.72f),
                                        Color(0xFF0E2538).copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = greetingLine,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF93D5EE)
                                )
                                Text(
                                    text = "Zanell",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = Color.White
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilledTonalIconButton(
                                    onClick = onToggleDarkMode,
                                    modifier = Modifier.testTag("home_theme_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDarkActive) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = "Ubah tema terang atau gelap"
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = onTogglePrivacyMode,
                                    modifier = Modifier.testTag("home_privacy_icon_button")
                                ) {
                                    Icon(
                                        imageVector = if (settings.privacyMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Aktifkan atau matikan Mode Privasi"
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        val summaryCaption = if (settings.privacyMode) {
                            "Mode Privasi aktif • Angka dan detail tugas sedang disamarkan"
                        } else if (pendingTasks.isEmpty()) {
                            "Semua tugas aktif sudah beres. Nikmati waktu istirahatmu!"
                        } else {
                            "${pendingTasks.size} tugas aktif menunggu diselesaikan di semester ini."
                        }
                        Text(
                            text = summaryCaption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewTaskClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_new_task_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_new_task))
                    }
                    FilledTonalButton(
                        onClick = onOpenVaultClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("home_open_vault_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_vault))
                    }
                }

                // Mode Privasi Pill Button
                Surface(
                    onClick = onTogglePrivacyMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_privacy_mode_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = if (settings.privacyMode) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (settings.privacyMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (settings.privacyMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = if (settings.privacyMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (settings.privacyMode) "Mode Privasi Aktif" else "Mode Privasi",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (settings.privacyMode) {
                                        "Ketuk untuk menampilkan kembali ringkasan & tenggat"
                                    } else {
                                        "Samarkan angka dan ringkasan saat dibuka di tempat umum"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (settings.privacyMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (settings.privacyMode) "ON" else "OFF",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.privacyMode) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Ringkasan Tugas Aktif
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Ringkasan Tugas Aktif",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricSummaryCard(
                        label = "Belum Mulai",
                        value = ZanellFormatters.maskIfPrivate(notStartedCount.toString(), settings.privacyMode, "••"),
                        icon = Icons.Rounded.Schedule,
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTasksTab
                    )
                    MetricSummaryCard(
                        label = "Proses",
                        value = ZanellFormatters.maskIfPrivate(inProgressCount.toString(), settings.privacyMode, "••"),
                        icon = Icons.Rounded.TaskAlt,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTasksTab
                    )
                    MetricSummaryCard(
                        label = "Selesai",
                        value = ZanellFormatters.maskIfPrivate(doneCount.toString(), settings.privacyMode, "••"),
                        icon = Icons.Rounded.CheckCircle,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTasksTab
                    )
                }
            }
        }

        // Tugas Terdekat / Tenggat Waktu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tenggat Terdekat",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Surface(
                    onClick = onOpenTasksTab,
                    shape = RoundedCornerShape(10.dp),
                    color = Color.Transparent,
                    modifier = Modifier.testTag("home_see_all_tasks_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Lihat semua",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (upcomingDeadlines.isEmpty()) {
            item {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "Belum ada tenggat tugas aktif",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Tambahkan tugas kuliah baru agar jadwal belajar selalu terpantau.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(upcomingDeadlines, key = { it.id }) { task ->
                UpcomingDeadlineCard(
                    task = task,
                    privacyMode = settings.privacyMode,
                    onClick = onOpenTasksTab
                )
            }
        }

        // Status Backup Terakhir
        item {
            Card(
                onClick = onOpenSettingsTab,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_backup_status_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Backup,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Status Backup Terakhir",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val backupText = ZanellFormatters.maskIfPrivate(
                            ZanellFormatters.formatDateTime(settings.lastBackupTimestamp),
                            settings.privacyMode,
                            "Disamarkan (Mode Privasi)"
                        )
                        MonoMetaText(text = backupText)
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Buka Pengaturan Backup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MetricSummaryCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UpcomingDeadlineCard(
    task: TaskEntity,
    privacyMode: Boolean,
    onClick: () -> Unit
) {
    val isUrgent = task.dueDateMillis != null &&
        (task.dueDateMillis - System.currentTimeMillis()) <= 2 * 24 * 60 * 60 * 1000L

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isUrgent && !privacyMode) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ZanellFormatters.maskIfPrivate(task.title, privacyMode, "Tugas Kuliah Disamarkan"),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ZanellFormatters.maskIfPrivate(
                        "${task.course} • ${task.semester}",
                        privacyMode,
                        "Mata Kuliah • •••"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TaskStatusBadge(status = task.taskStatus)
                    MonoMetaText(
                        text = ZanellFormatters.maskIfPrivate(
                            ZanellFormatters.formatRelativeDeadline(task.dueDateMillis),
                            privacyMode,
                            "•••"
                        ),
                        color = if (isUrgent && !privacyMode) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
