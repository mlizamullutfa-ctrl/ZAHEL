package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.ai.AiResult
import com.example.data.ai.GeminiClient
import com.example.data.local.BackupManager
import com.example.data.local.BackupSummary
import com.example.data.local.SecretNoteEntity
import com.example.data.local.StorageStats
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.local.VaultFileManager
import com.example.data.local.VaultPhotoCategory
import com.example.data.local.VaultPhotoEntity
import com.example.data.local.ZanellDatabase
import com.example.data.local.ZanellPreferences
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

class ZanellRepository(context: Context) {

    private val appContext = context.applicationContext
    private val database = ZanellDatabase.getInstance(appContext)
    private val taskDao = database.taskDao()
    private val vaultPhotoDao = database.vaultPhotoDao()
    private val secretNoteDao = database.secretNoteDao()
    private val preferences = ZanellPreferences(appContext)
    private val vaultFileManager = VaultFileManager(appContext)
    private val backupManager = BackupManager(
        context = appContext,
        taskDao = taskDao,
        secretNoteDao = secretNoteDao,
        vaultPhotoDao = vaultPhotoDao,
        vaultFileManager = vaultFileManager
    )
    private val geminiClient = GeminiClient()
    private val seeder = SampleDataSeeder(
        taskDao = taskDao,
        secretNoteDao = secretNoteDao,
        vaultPhotoDao = vaultPhotoDao,
        vaultFileManager = vaultFileManager,
        preferences = preferences
    )

    val tasksFlow: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    val vaultPhotosFlow: Flow<List<VaultPhotoEntity>> = vaultPhotoDao.observeAllPhotos()
    val secretNotesFlow: Flow<List<SecretNoteEntity>> = secretNoteDao.observeAllNotes()
    val settingsFlow: Flow<UserSettings> = preferences.settingsFlow

    suspend fun initializeApp() {
        seeder.seedIfFirstLaunch()
    }

    // --- Tasks ---
    suspend fun saveTask(task: TaskEntity) {
        taskDao.upsertTask(task.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateTaskStatus(task: TaskEntity, status: TaskStatus) {
        taskDao.upsertTask(task.copy(status = status.name, updatedAt = System.currentTimeMillis()))
    }

    suspend fun duplicateTask(task: TaskEntity) {
        val now = System.currentTimeMillis()
        val copy = task.copy(
            id = UUID.randomUUID().toString(),
            title = "${task.title} (Salinan)",
            status = TaskStatus.BELUM_MULAI.name,
            isSample = false,
            createdAt = now,
            updatedAt = now
        )
        taskDao.upsertTask(copy)
    }

    suspend fun deleteTask(id: String) {
        taskDao.deleteTaskById(id)
    }

    // --- Vault Photos ---
    fun getVaultPhotoFile(fileName: String): File? = vaultFileManager.resolveSafeFile(fileName)

    suspend fun addVaultPhoto(
        uri: Uri,
        title: String,
        category: VaultPhotoCategory,
        expiryDateMillis: Long?,
        note: String
    ): Result<VaultPhotoEntity> {
        return vaultFileManager.importAndCompressImage(uri).map { saved ->
            val entity = VaultPhotoEntity(
                id = UUID.randomUUID().toString(),
                title = title.trim().ifEmpty { "Dokumen Penting" },
                category = category.name,
                expiryDateMillis = expiryDateMillis,
                note = note.trim(),
                fileName = saved.fileName,
                sizeBytes = saved.sizeBytes,
                extractedText = "",
                isSample = false,
                createdAt = System.currentTimeMillis()
            )
            vaultPhotoDao.upsertPhoto(entity)
            entity
        }
    }

    suspend fun updateVaultPhotoMetadata(photo: VaultPhotoEntity) {
        vaultPhotoDao.upsertPhoto(photo)
    }

    suspend fun deleteVaultPhoto(photo: VaultPhotoEntity) {
        vaultPhotoDao.deletePhotoById(photo.id)
        vaultFileManager.deleteImageFile(photo.fileName)
    }

    suspend fun exportVaultPhoto(photo: VaultPhotoEntity, destinationUri: Uri): Result<Unit> {
        return vaultFileManager.exportImageToUri(photo.fileName, destinationUri)
    }

    // --- Secret Notes ---
    suspend fun saveSecretNote(note: SecretNoteEntity) {
        secretNoteDao.upsertNote(note.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteSecretNote(id: String) {
        secretNoteDao.deleteNoteById(id)
    }

    // --- Preferences & PIN ---
    suspend fun verifyPin(pin: String): Boolean = preferences.verifyPin(pin)

    suspend fun updatePin(currentPin: String, newPin: String): Result<Unit> =
        preferences.updatePin(currentPin, newPin)

    suspend fun setThemeMode(mode: ThemeMode) = preferences.setThemeMode(mode)

    suspend fun togglePrivacyMode() = preferences.togglePrivacyMode()

    suspend fun setAutoLockSeconds(seconds: Int) = preferences.setAutoLockSeconds(seconds)

    suspend fun setGeminiApiKey(apiKey: String) = preferences.setGeminiApiKey(apiKey)

    // --- Sample Cleanup & Storage ---
    suspend fun clearSampleData() {
        val samplePhotos = vaultPhotoDao.getSamplePhotosOnce()
        samplePhotos.forEach { vaultFileManager.deleteImageFile(it.fileName) }
        taskDao.deleteSampleTasks()
        secretNoteDao.deleteSampleNotes()
        vaultPhotoDao.deleteSamplePhotos()
    }

    suspend fun getStorageStats(): StorageStats = vaultFileManager.calculateStorageStats()

    // --- JSON Backup ---
    suspend fun exportBackup(destinationUri: Uri): Result<BackupSummary> {
        val result = backupManager.exportToJsonUri(destinationUri)
        if (result.isSuccess) {
            preferences.setLastBackupTimestamp(System.currentTimeMillis())
        }
        return result
    }

    suspend fun importBackup(sourceUri: Uri): Result<BackupSummary> {
        return backupManager.importFromJsonUri(sourceUri)
    }

    // --- Gemini AI ---
    suspend fun summarizeTaskNotes(title: String, course: String, notes: String): AiResult {
        val apiKey = preferences.getGeminiApiKeyOnce()
        return geminiClient.summarizeNotes(apiKey, title, course, notes)
    }

    suspend fun breakDownTask(title: String, course: String, tags: String, notes: String): AiResult {
        val apiKey = preferences.getGeminiApiKeyOnce()
        return geminiClient.breakDownTask(apiKey, title, course, tags, notes)
    }

    suspend fun extractTextFromVaultPhoto(photo: VaultPhotoEntity): AiResult {
        val apiKey = preferences.getGeminiApiKeyOnce()
        if (apiKey.isBlank()) return AiResult.MissingApiKey
        val base64 = vaultFileManager.readImageBase64(photo.fileName)
            ?: return AiResult.Error("File foto tidak ditemukan di penyimpanan brankas.")
        val result = geminiClient.extractTextFromImage(apiKey, base64, photo.title)
        if (result is AiResult.Success) {
            vaultPhotoDao.upsertPhoto(photo.copy(extractedText = result.text))
        }
        return result
    }
}
