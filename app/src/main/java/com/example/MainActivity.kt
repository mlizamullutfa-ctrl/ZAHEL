package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.ThemeMode
import com.example.data.local.VaultPhotoEntity
import com.example.ui.components.AiResultDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.ZanellTheme
import com.example.ui.viewmodel.ZanellTab
import com.example.ui.viewmodel.ZanellViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: ZanellViewModel = viewModel()
            ZanellApp(viewModel = viewModel)
        }
    }
}

@Composable
fun ZanellApp(viewModel: ZanellViewModel) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val vaultPhotos by viewModel.vaultPhotos.collectAsStateWithLifecycle()
    val secretNotes by viewModel.secretNotes.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val openNewTaskTrigger by viewModel.openNewTaskTrigger.collectAsStateWithLifecycle()
    val isVaultUnlocked by viewModel.isVaultUnlocked.collectAsStateWithLifecycle()
    val pinError by viewModel.pinError.collectAsStateWithLifecycle()
    val secondsRemaining by viewModel.vaultSecondsRemaining.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingPickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingDownloadPhoto by remember { mutableStateOf<VaultPhotoEntity?>(null) }
    var pendingAiNoteInsert by remember { mutableStateOf<String?>(null) }

    // Auto-lock Brankas when app goes to background or screen locks
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = selectedTab != ZanellTab.HOME) {
        viewModel.selectTab(ZanellTab.HOME)
    }

    // Zero-permission Photo Picker for Vault
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPickedPhotoUri = uri
        }
    }

    // Zero-permission SAF Export JSON
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson(uri)
        }
    }

    // Zero-permission SAF Import JSON
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupJson(uri)
        }
    }

    // Zero-permission SAF Download single Vault photo
    val downloadPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val photo = pendingDownloadPhoto
        pendingDownloadPhoto = null
        if (uri != null && photo != null) {
            viewModel.exportVaultPhoto(photo, uri)
        }
    }

    val hasSampleData = remember(tasks, vaultPhotos, secretNotes) {
        tasks.any { it.isSample } || vaultPhotos.any { it.isSample } || secretNotes.any { it.isSample }
    }

    ZanellTheme(themeMode = settings.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 720.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            ZanellTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("nav_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            ZanellTab.entries.forEach { tab ->
                                val selected = selectedTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    modifier = Modifier.testTag("rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val contentModifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)

                        when (selectedTab) {
                            ZanellTab.HOME -> {
                                HomeScreen(
                                    tasks = tasks,
                                    settings = settings,
                                    onNewTaskClick = { viewModel.openNewTaskFromHome() },
                                    onOpenVaultClick = { viewModel.openVaultFromHome() },
                                    onTogglePrivacyMode = { viewModel.togglePrivacyMode() },
                                    onToggleDarkMode = {
                                        val nextMode = when (settings.themeMode) {
                                            ThemeMode.DARK -> ThemeMode.LIGHT
                                            ThemeMode.LIGHT -> ThemeMode.DARK
                                            ThemeMode.SYSTEM -> ThemeMode.DARK
                                        }
                                        viewModel.setThemeMode(nextMode)
                                    },
                                    onOpenTasksTab = { viewModel.selectTab(ZanellTab.TASKS) },
                                    onOpenSettingsTab = { viewModel.selectTab(ZanellTab.SETTINGS) },
                                    modifier = contentModifier
                                )
                            }

                            ZanellTab.TASKS -> {
                                TasksScreen(
                                    tasks = tasks,
                                    privacyMode = settings.privacyMode,
                                    hasGeminiKey = settings.hasGeminiApiKey,
                                    openNewTaskTrigger = openNewTaskTrigger,
                                    pendingAiNoteInsert = pendingAiNoteInsert,
                                    onConsumeNewTaskTrigger = { viewModel.consumeNewTaskTrigger() },
                                    onConsumeAiNoteInsert = { pendingAiNoteInsert = null },
                                    onSaveTask = { viewModel.saveTask(it) },
                                    onUpdateStatus = { task, status -> viewModel.updateTaskStatus(task, status) },
                                    onDuplicateTask = { viewModel.duplicateTask(it) },
                                    onDeleteTask = { viewModel.deleteTask(it) },
                                    onRunSummarize = { title, course, notes ->
                                        viewModel.runSummarizeNotes(title, course, notes)
                                    },
                                    onRunBreakDown = { title, course, tags, notes ->
                                        viewModel.runBreakDownTask(title, course, tags, notes)
                                    },
                                    modifier = contentModifier
                                )
                            }

                            ZanellTab.VAULT -> {
                                VaultScreen(
                                    isUnlocked = isVaultUnlocked,
                                    isDefaultPin = settings.isDefaultPin,
                                    pinError = pinError,
                                    secondsRemaining = secondsRemaining,
                                    photos = vaultPhotos,
                                    secretNotes = secretNotes,
                                    pendingPickedPhotoUri = pendingPickedPhotoUri,
                                    onClearPendingPickedPhoto = { pendingPickedPhotoUri = null },
                                    onAttemptUnlock = { viewModel.attemptUnlockVault(it) },
                                    onClearPinError = { viewModel.clearPinError() },
                                    onLockNow = { viewModel.lockVault(silent = false) },
                                    onTouchActivity = { viewModel.touchVaultActivity() },
                                    onLaunchPhotoPicker = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onAddVaultPhoto = { uri, title, cat, expiry, note ->
                                        viewModel.addVaultPhoto(uri, title, cat, expiry, note)
                                    },
                                    onResolvePhotoFile = { fileName -> viewModel.getVaultPhotoFile(fileName) },
                                    onExtractPhotoText = { photo -> viewModel.runExtractTextFromPhoto(photo) },
                                    onDownloadPhoto = { photo ->
                                        pendingDownloadPhoto = photo
                                        val safeName = photo.title
                                            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
                                            .take(32)
                                            .ifBlank { "dokumen_zanell" }
                                        downloadPhotoLauncher.launch("${safeName}.jpg")
                                    },
                                    onDeletePhoto = { viewModel.deleteVaultPhoto(it) },
                                    onSaveSecretNote = { viewModel.saveSecretNote(it) },
                                    onDeleteSecretNote = { viewModel.deleteSecretNote(it) },
                                    onShowMessage = { viewModel.showMessage(it) },
                                    modifier = contentModifier
                                )
                            }

                            ZanellTab.SETTINGS -> {
                                SettingsScreen(
                                    settings = settings,
                                    storageStats = storageStats,
                                    hasSampleData = hasSampleData,
                                    onSetThemeMode = { viewModel.setThemeMode(it) },
                                    onUpdatePin = { current, newPin, cb -> viewModel.updatePin(current, newPin, cb) },
                                    onSetAutoLockSeconds = { viewModel.setAutoLockSeconds(it) },
                                    onSaveGeminiApiKey = { viewModel.saveGeminiApiKey(it) },
                                    onExportJsonClick = {
                                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                        exportJsonLauncher.launch("zanell_backup_${stamp}.json")
                                    },
                                    onImportJsonClick = {
                                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onClearSampleData = { viewModel.clearSampleData() },
                                    modifier = contentModifier
                                )
                            }
                        }
                    }
                }
            }

            AiResultDialog(
                aiState = aiState,
                onDismiss = { viewModel.clearAiState() },
                onGoToSettings = { viewModel.navigateToSettingsFromAi() },
                onInsertResult = if (selectedTab == ZanellTab.TASKS) {
                    { text -> pendingAiNoteInsert = text }
                } else null,
                onCopied = { viewModel.showMessage("Hasil AI disalin ke clipboard.") }
            )
        }
    }
}

private fun tabIcon(tab: ZanellTab, selected: Boolean) = when (tab) {
    ZanellTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    ZanellTab.TASKS -> if (selected) Icons.Rounded.TaskAlt else Icons.Outlined.TaskAlt
    ZanellTab.VAULT -> if (selected) Icons.Rounded.Lock else Icons.Outlined.Lock
    ZanellTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
