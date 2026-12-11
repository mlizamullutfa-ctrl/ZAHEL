package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ZanellRepository
import com.example.data.ai.AiResult
import com.example.data.local.SecretNoteEntity
import com.example.data.local.StorageStats
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.ThemeMode
import com.example.data.local.UserSettings
import com.example.data.local.VaultPhotoCategory
import com.example.data.local.VaultPhotoEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class ZanellTab(val route: String, val label: String) {
    HOME("beranda", "Beranda"),
    TASKS("tugas", "Tugas"),
    VAULT("brankas", "Brankas"),
    SETTINGS("pengaturan", "Pengaturan")
}

data class AiPanelState(
    val isLoading: Boolean = false,
    val title: String = "",
    val content: String = "",
    val error: String? = null,
    val missingApiKey: Boolean = false
)

class ZanellViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ZanellRepository(application)

    val tasks: StateFlow<List<TaskEntity>> = repository.tasksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val vaultPhotos: StateFlow<List<VaultPhotoEntity>> = repository.vaultPhotosFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val secretNotes: StateFlow<List<SecretNoteEntity>> = repository.secretNotesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val settings: StateFlow<UserSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    private val _selectedTab = MutableStateFlow(ZanellTab.HOME)
    val selectedTab: StateFlow<ZanellTab> = _selectedTab.asStateFlow()

    private val _openNewTaskTrigger = MutableStateFlow(false)
    val openNewTaskTrigger: StateFlow<Boolean> = _openNewTaskTrigger.asStateFlow()

    // Vault Lock State
    private val _isVaultUnlocked = MutableStateFlow(false)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _pinError = MutableStateFlow<String?>(null)
    val pinError: StateFlow<String?> = _pinError.asStateFlow()

    private val _vaultSecondsRemaining = MutableStateFlow<Int?>(null)
    val vaultSecondsRemaining: StateFlow<Int?> = _vaultSecondsRemaining.asStateFlow()

    private val _storageStats = MutableStateFlow(StorageStats(0L, 0L, 0L, 0))
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _aiState = MutableStateFlow(AiPanelState())
    val aiState: StateFlow<AiPanelState> = _aiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var autoLockJob: Job? = null

    init {
        viewModelScope.launch {
            repository.initializeApp()
            refreshStorageStats()
        }
    }

    fun selectTab(tab: ZanellTab) {
        if (_selectedTab.value == ZanellTab.VAULT && tab != ZanellTab.VAULT && _isVaultUnlocked.value) {
            lockVault(silent = true)
        }
        _selectedTab.value = tab
        if (tab == ZanellTab.SETTINGS) {
            refreshStorageStats()
        }
    }

    fun openNewTaskFromHome() {
        _openNewTaskTrigger.value = true
        selectTab(ZanellTab.TASKS)
    }

    fun consumeNewTaskTrigger() {
        _openNewTaskTrigger.value = false
    }

    fun openVaultFromHome() {
        selectTab(ZanellTab.VAULT)
    }

    fun navigateToSettingsFromAi() {
        clearAiState()
        selectTab(ZanellTab.SETTINGS)
    }

    // --- Privacy & Theme ---
    fun togglePrivacyMode() {
        viewModelScope.launch {
            repository.togglePrivacyMode()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.setThemeMode(mode)
        }
    }

    // --- Tasks ---
    fun saveTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.saveTask(task)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Tugas \"${task.title}\" tersimpan.")
        }
    }

    fun updateTaskStatus(task: TaskEntity, status: TaskStatus) {
        viewModelScope.launch {
            repository.updateTaskStatus(task, status)
        }
    }

    fun duplicateTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.duplicateTask(task)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Tugas berhasil diduplikasi.")
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task.id)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Tugas \"${task.title}\" dihapus.")
        }
    }

    // --- Vault PIN & Auto-Lock ---
    fun attemptUnlockVault(pin: String) {
        viewModelScope.launch {
            if (pin.length !in 4..6) {
                _pinError.value = "Masukkan PIN 4 sampai 6 digit."
                return@launch
            }
            val ok = repository.verifyPin(pin)
            if (ok) {
                _pinError.value = null
                _isVaultUnlocked.value = true
                touchVaultActivity()
            } else {
                _pinError.value = "PIN salah. Coba lagi."
            }
        }
    }

    fun clearPinError() {
        _pinError.value = null
    }

    fun touchVaultActivity() {
        if (!_isVaultUnlocked.value) return
        autoLockJob?.cancel()
        val timeout = settings.value.autoLockSeconds
        if (timeout <= 0) {
            _vaultSecondsRemaining.value = null
            return
        }
        autoLockJob = viewModelScope.launch {
            var remaining = timeout
            while (remaining > 0 && _isVaultUnlocked.value) {
                _vaultSecondsRemaining.value = remaining
                delay(1000L)
                remaining -= 1
            }
            if (_isVaultUnlocked.value) {
                lockVault(silent = false, reason = "Brankas dikunci otomatis karena tidak aktif.")
            }
        }
    }

    fun lockVault(silent: Boolean = false, reason: String = "Brankas telah dikunci.") {
        autoLockJob?.cancel()
        autoLockJob = null
        val wasUnlocked = _isVaultUnlocked.value
        _isVaultUnlocked.value = false
        _vaultSecondsRemaining.value = null
        if (!silent && wasUnlocked) {
            _snackbarMessages.tryEmit(reason)
        }
    }

    fun onAppBackgrounded() {
        if (_isVaultUnlocked.value) {
            lockVault(silent = true)
        }
    }

    // --- Vault Photos & Secret Notes ---
    fun getVaultPhotoFile(fileName: String): File? = repository.getVaultPhotoFile(fileName)

    fun addVaultPhoto(
        uri: Uri,
        title: String,
        category: VaultPhotoCategory,
        expiryDateMillis: Long?,
        note: String
    ) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.addVaultPhoto(uri, title, category, expiryDateMillis, note)
                .onSuccess { saved ->
                    refreshStorageStats()
                    val kb = (saved.sizeBytes / 1024L).coerceAtLeast(1L)
                    _snackbarMessages.tryEmit("Foto tersimpan & dikompres (${kb} KB).")
                }
                .onFailure { err ->
                    _snackbarMessages.tryEmit(err.message ?: "Gagal menyimpan foto ke brankas.")
                }
        }
    }

    fun updateVaultPhoto(photo: VaultPhotoEntity) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.updateVaultPhotoMetadata(photo)
            _snackbarMessages.tryEmit("Detail foto brankas diperbarui.")
        }
    }

    fun deleteVaultPhoto(photo: VaultPhotoEntity) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.deleteVaultPhoto(photo)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Foto \"${photo.title}\" dihapus dari brankas.")
        }
    }

    fun exportVaultPhoto(photo: VaultPhotoEntity, destinationUri: Uri) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.exportVaultPhoto(photo, destinationUri)
                .onSuccess {
                    _snackbarMessages.tryEmit("Foto berhasil diunduh ke perangkat.")
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.message ?: "Gagal mengunduh foto.")
                }
        }
    }

    fun saveSecretNote(note: SecretNoteEntity) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.saveSecretNote(note)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Catatan rahasia tersimpan.")
        }
    }

    fun deleteSecretNote(note: SecretNoteEntity) {
        touchVaultActivity()
        viewModelScope.launch {
            repository.deleteSecretNote(note.id)
            refreshStorageStats()
            _snackbarMessages.tryEmit("Catatan rahasia dihapus.")
        }
    }

    // --- Settings, PIN, Sample Data & Backup ---
    fun updatePin(currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            repository.updatePin(currentPin, newPin)
                .onSuccess {
                    onResult(true, "PIN Brankas berhasil diperbarui.")
                    _snackbarMessages.tryEmit("PIN Brankas berhasil diperbarui.")
                }
                .onFailure { err ->
                    onResult(false, err.message ?: "Gagal mengganti PIN.")
                }
        }
    }

    fun setAutoLockSeconds(seconds: Int) {
        viewModelScope.launch {
            repository.setAutoLockSeconds(seconds)
            if (_isVaultUnlocked.value) {
                touchVaultActivity()
            }
            _snackbarMessages.tryEmit("Durasi auto-lock diperbarui.")
        }
    }

    fun saveGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.setGeminiApiKey(apiKey)
            val msg = if (apiKey.trim().isEmpty()) {
                "Gemini API Key dihapus."
            } else {
                "Gemini API Key pribadi tersimpan secara lokal."
            }
            _snackbarMessages.tryEmit(msg)
        }
    }

    fun clearSampleData() {
        viewModelScope.launch {
            repository.clearSampleData()
            refreshStorageStats()
            _snackbarMessages.tryEmit("Semua data contoh telah dibersihkan.")
        }
    }

    fun exportBackupJson(destinationUri: Uri) {
        viewModelScope.launch {
            repository.exportBackup(destinationUri)
                .onSuccess { summary ->
                    refreshStorageStats()
                    _snackbarMessages.tryEmit(
                        "Backup selesai: ${summary.taskCount} tugas, ${summary.secretNoteCount} catatan, ${summary.vaultPhotoCount} foto."
                    )
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.message ?: "Gagal mengekspor data JSON.")
                }
        }
    }

    fun importBackupJson(sourceUri: Uri) {
        viewModelScope.launch {
            repository.importBackup(sourceUri)
                .onSuccess { summary ->
                    refreshStorageStats()
                    _snackbarMessages.tryEmit(
                        "Pulihkan data berhasil: ${summary.taskCount} tugas, ${summary.secretNoteCount} catatan, ${summary.vaultPhotoCount} foto."
                    )
                }
                .onFailure {
                    _snackbarMessages.tryEmit(it.message ?: "File backup JSON tidak valid.")
                }
        }
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = repository.getStorageStats()
        }
    }

    // --- AI Actions ---
    fun runSummarizeNotes(title: String, course: String, notes: String) {
        viewModelScope.launch {
            _aiState.value = AiPanelState(isLoading = true, title = "Ringkasan Catatan AI")
            when (val res = repository.summarizeTaskNotes(title, course, notes)) {
                is AiResult.Success -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Ringkasan Catatan AI",
                    content = res.text
                )
                is AiResult.MissingApiKey -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Gemini API Key Belum Diatur",
                    missingApiKey = true
                )
                is AiResult.Error -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Ringkasan Catatan AI",
                    error = res.message
                )
            }
        }
    }

    fun runBreakDownTask(title: String, course: String, tags: String, notes: String) {
        viewModelScope.launch {
            _aiState.value = AiPanelState(isLoading = true, title = "Langkah Pengerjaan Tugas")
            when (val res = repository.breakDownTask(title, course, tags, notes)) {
                is AiResult.Success -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Langkah Pengerjaan Tugas",
                    content = res.text
                )
                is AiResult.MissingApiKey -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Gemini API Key Belum Diatur",
                    missingApiKey = true
                )
                is AiResult.Error -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Langkah Pengerjaan Tugas",
                    error = res.message
                )
            }
        }
    }

    fun runExtractTextFromPhoto(photo: VaultPhotoEntity) {
        touchVaultActivity()
        viewModelScope.launch {
            _aiState.value = AiPanelState(isLoading = true, title = "Ekstrak Teks Gambar AI")
            when (val res = repository.extractTextFromVaultPhoto(photo)) {
                is AiResult.Success -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Teks Terbaca: ${photo.title}",
                    content = res.text
                )
                is AiResult.MissingApiKey -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Gemini API Key Belum Diatur",
                    missingApiKey = true
                )
                is AiResult.Error -> _aiState.value = AiPanelState(
                    isLoading = false,
                    title = "Ekstrak Teks Gambar AI",
                    error = res.message
                )
            }
        }
    }

    fun clearAiState() {
        _aiState.value = AiPanelState()
    }

    fun showMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }
}
