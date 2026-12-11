package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class BackupSummary(
    val taskCount: Int,
    val secretNoteCount: Int,
    val vaultPhotoCount: Int
)

class BackupManager(
    private val context: Context,
    private val taskDao: TaskDao,
    private val secretNoteDao: SecretNoteDao,
    private val vaultPhotoDao: VaultPhotoDao,
    private val vaultFileManager: VaultFileManager
) {

    suspend fun exportToJsonUri(destinationUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tasks = taskDao.getAllTasksOnce()
                val notes = secretNoteDao.getAllNotesOnce()
                val photos = vaultPhotoDao.getAllPhotosOnce()

                val root = JSONObject().apply {
                    put("app", "Zanell")
                    put("schemaVersion", 1)
                    put("exportedAt", System.currentTimeMillis())

                    val tasksArray = JSONArray()
                    tasks.forEach { t ->
                        tasksArray.put(JSONObject().apply {
                            put("id", t.id)
                            put("title", t.title)
                            put("course", t.course)
                            put("semester", t.semester)
                            put("isArchived", t.isArchived)
                            if (t.dueDateMillis != null) put("dueDateMillis", t.dueDateMillis)
                            put("status", t.status)
                            put("tags", t.tags)
                            put("notes", t.notes)
                            put("lecturerFeedback", t.lecturerFeedback)
                            put("grade", t.grade)
                            put("isSample", t.isSample)
                            put("createdAt", t.createdAt)
                            put("updatedAt", t.updatedAt)
                        })
                    }
                    put("tasks", tasksArray)

                    val notesArray = JSONArray()
                    notes.forEach { n ->
                        notesArray.put(JSONObject().apply {
                            put("id", n.id)
                            put("title", n.title)
                            put("content", n.content)
                            put("category", n.category)
                            put("isSample", n.isSample)
                            put("createdAt", n.createdAt)
                            put("updatedAt", n.updatedAt)
                        })
                    }
                    put("secretNotes", notesArray)

                    val photosArray = JSONArray()
                    photos.forEach { p ->
                        val base64 = vaultFileManager.readImageBase64(p.fileName)
                        photosArray.put(JSONObject().apply {
                            put("id", p.id)
                            put("title", p.title)
                            put("category", p.category)
                            if (p.expiryDateMillis != null) put("expiryDateMillis", p.expiryDateMillis)
                            put("note", p.note)
                            put("fileName", p.fileName)
                            put("sizeBytes", p.sizeBytes)
                            put("extractedText", p.extractedText)
                            put("isSample", p.isSample)
                            put("createdAt", p.createdAt)
                            if (base64 != null) put("imageBase64", base64)
                        })
                    }
                    put("vaultPhotos", photosArray)
                }

                val jsonString = root.toString(2)
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    out.write(jsonString.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Gagal menulis file backup JSON.")

                BackupSummary(
                    taskCount = tasks.size,
                    secretNoteCount = notes.size,
                    vaultPhotoCount = photos.size
                )
            }
        }

    suspend fun importFromJsonUri(sourceUri: Uri): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val jsonText = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.readBytes().toString(Charsets.UTF_8)
                } ?: throw IllegalStateException("Gagal membaca file backup JSON.")

                if (jsonText.length > 40 * 1024 * 1024) {
                    throw IllegalArgumentException("Ukuran file backup terlalu besar (maksimal 40 MB).")
                }

                val root = JSONObject(jsonText)
                val appTag = root.optString("app", "")
                if (appTag.isNotEmpty() && !appTag.equals("Zanell", ignoreCase = true)) {
                    throw IllegalArgumentException("File JSON bukan backup Zanell yang valid.")
                }

                val importedTasks = mutableListOf<TaskEntity>()
                val tasksArray = root.optJSONArray("tasks") ?: JSONArray()
                for (i in 0 until tasksArray.length()) {
                    val obj = tasksArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    if (title.isEmpty()) continue
                    importedTasks.add(
                        TaskEntity(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            course = obj.optString("course", "Umum"),
                            semester = obj.optString("semester", "Semester 5"),
                            isArchived = obj.optBoolean("isArchived", false),
                            dueDateMillis = if (obj.has("dueDateMillis") && !obj.isNull("dueDateMillis")) {
                                obj.optLong("dueDateMillis")
                            } else null,
                            status = TaskStatus.fromString(obj.optString("status")).name,
                            tags = obj.optString("tags", ""),
                            notes = obj.optString("notes", ""),
                            lecturerFeedback = obj.optString("lecturerFeedback", ""),
                            grade = obj.optString("grade", ""),
                            isSample = obj.optBoolean("isSample", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }

                val importedNotes = mutableListOf<SecretNoteEntity>()
                val notesArray = root.optJSONArray("secretNotes") ?: JSONArray()
                for (i in 0 until notesArray.length()) {
                    val obj = notesArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    if (title.isEmpty()) continue
                    importedNotes.add(
                        SecretNoteEntity(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            content = obj.optString("content", ""),
                            category = obj.optString("category", "Pribadi"),
                            isSample = obj.optBoolean("isSample", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                        )
                    )
                }

                val importedPhotos = mutableListOf<VaultPhotoEntity>()
                val photosArray = root.optJSONArray("vaultPhotos") ?: JSONArray()
                for (i in 0 until photosArray.length()) {
                    val obj = photosArray.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "").trim()
                    val base64 = obj.optString("imageBase64", "")
                    if (title.isEmpty() || base64.isBlank()) continue
                    val saved = vaultFileManager.saveBase64Image(
                        base64Data = base64,
                        preferredFileName = obj.optString("fileName").ifBlank { null }
                    ) ?: continue
                    importedPhotos.add(
                        VaultPhotoEntity(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            category = VaultPhotoCategory.fromString(obj.optString("category")).name,
                            expiryDateMillis = if (obj.has("expiryDateMillis") && !obj.isNull("expiryDateMillis")) {
                                obj.optLong("expiryDateMillis")
                            } else null,
                            note = obj.optString("note", ""),
                            fileName = saved.fileName,
                            sizeBytes = saved.sizeBytes,
                            extractedText = obj.optString("extractedText", ""),
                            isSample = obj.optBoolean("isSample", false),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }

                if (importedTasks.isNotEmpty()) taskDao.upsertTasks(importedTasks)
                if (importedNotes.isNotEmpty()) secretNoteDao.upsertNotes(importedNotes)
                if (importedPhotos.isNotEmpty()) vaultPhotoDao.upsertPhotos(importedPhotos)

                BackupSummary(
                    taskCount = importedTasks.size,
                    secretNoteCount = importedNotes.size,
                    vaultPhotoCount = importedPhotos.size
                )
            }
        }
}
