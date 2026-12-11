package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class TaskStatus(val label: String) {
    BELUM_MULAI("Belum Mulai"),
    PROSES("Proses"),
    SELESAI("Selesai");

    companion object {
        fun fromString(value: String?): TaskStatus {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: BELUM_MULAI
        }
    }
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val course: String,
    val semester: String,
    val isArchived: Boolean = false,
    val dueDateMillis: Long? = null,
    val status: String = TaskStatus.BELUM_MULAI.name,
    val tags: String = "", // Comma-separated tags, e.g. "Ujian,Revisi,Kelompok,Skripsi"
    val notes: String = "",
    val lecturerFeedback: String = "",
    val grade: String = "",
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val taskStatus: TaskStatus
        get() = TaskStatus.fromString(status)

    val tagList: List<String>
        get() = tags.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}
