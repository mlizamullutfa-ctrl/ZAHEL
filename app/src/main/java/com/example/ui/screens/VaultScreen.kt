package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NoteAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SecretNoteEntity
import com.example.data.local.VaultPhotoCategory
import com.example.data.local.VaultPhotoEntity
import com.example.ui.components.MonoMetaText
import com.example.ui.components.ZanellFormatters
import com.example.ui.theme.JetBrainsMono
import java.io.File

@Composable
fun VaultScreen(
    isUnlocked: Boolean,
    isDefaultPin: Boolean,
    pinError: String?,
    secondsRemaining: Int?,
    photos: List<VaultPhotoEntity>,
    secretNotes: List<SecretNoteEntity>,
    pendingPickedPhotoUri: Uri?,
    onClearPendingPickedPhoto: () -> Unit,
    onAttemptUnlock: (String) -> Unit,
    onClearPinError: () -> Unit,
    onLockNow: () -> Unit,
    onTouchActivity: () -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onAddVaultPhoto: (Uri, String, VaultPhotoCategory, Long?, String) -> Unit,
    onResolvePhotoFile: (String) -> File?,
    onExtractPhotoText: (VaultPhotoEntity) -> Unit,
    onDownloadPhoto: (VaultPhotoEntity) -> Unit,
    onDeletePhoto: (VaultPhotoEntity) -> Unit,
    onSaveSecretNote: (SecretNoteEntity) -> Unit,
    onDeleteSecretNote: (SecretNoteEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isUnlocked) {
        VaultPinLockView(
            isDefaultPin = isDefaultPin,
            pinError = pinError,
            onClearError = onClearPinError,
            onUnlock = onAttemptUnlock,
            modifier = modifier
        )
        return
    }

    var selectedVaultTab by remember { mutableStateOf(0) }
    var selectedCategory by remember { mutableStateOf<VaultPhotoCategory?>(null) }
    var previewPhotoId by remember { mutableStateOf<String?>(null) }
    var editingNote by remember { mutableStateOf<SecretNoteEntity?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var deletingNote by remember { mutableStateOf<SecretNoteEntity?>(null) }
    val revealedNoteIds = remember { mutableStateMapOf<String, Boolean>() }
    val clipboard = LocalClipboardManager.current

    val filteredPhotos = remember(photos, selectedCategory) {
        if (selectedCategory == null) photos else photos.filter { it.photoCategory == selectedCategory }
    }
    val previewPhoto = remember(photos, previewPhotoId) {
        photos.firstOrNull { it.id == previewPhotoId }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Unlocked Header with Lock Now & Auto-lock timer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Brankas Pribadi", style = MaterialTheme.typography.headlineSmall)
                }
                val timerText = if (secondsRemaining != null) {
                    "Terkunci otomatis dalam ${secondsRemaining}d • Tersembunyi dari pencarian"
                } else {
                    "Terkunci saat pindah tab/aplikasi • Tersembunyi dari pencarian"
                }
                Text(
                    text = timerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilledTonalButton(
                onClick = onLockNow,
                modifier = Modifier.testTag("vault_lock_now_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_lock_now))
            }
        }

        // Sub-tabs: Galeri Foto Penting | Catatan Rahasia
        TabRow(selectedTabIndex = selectedVaultTab) {
            Tab(
                selected = selectedVaultTab == 0,
                onClick = {
                    onTouchActivity()
                    selectedVaultTab = 0
                },
                icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Foto Penting (${photos.size})") },
                modifier = Modifier.testTag("vault_tab_photos")
            )
            Tab(
                selected = selectedVaultTab == 1,
                onClick = {
                    onTouchActivity()
                    selectedVaultTab = 1
                },
                icon = { Icon(Icons.Rounded.NoteAlt, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Catatan Rahasia (${secretNotes.size})") },
                modifier = Modifier.testTag("vault_tab_notes")
            )
        }

        if (selectedVaultTab == 0) {
            // Photo Gallery Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = {
                            onTouchActivity()
                            selectedCategory = null
                        },
                        label = { Text("Semua") }
                    )
                    VaultPhotoCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = {
                                onTouchActivity()
                                selectedCategory = if (selectedCategory == cat) null else cat
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        onTouchActivity()
                        onLaunchPhotoPicker()
                    },
                    modifier = Modifier.testTag("vault_upload_photo_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unggah")
                }
            }

            if (filteredPhotos.isEmpty()) {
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
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text("Belum ada foto di kategori ini", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Unggah foto KTM, KTP, bukti pembayaran, atau catatan penting. Kompresi otomatis menjaga memori tetap ringan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredPhotos, key = { it.id }) { photo ->
                        val file = remember(photo.fileName) { onResolvePhotoFile(photo.fileName) }
                        VaultPhotoGridCard(
                            photo = photo,
                            file = file,
                            onClick = {
                                onTouchActivity()
                                previewPhotoId = photo.id
                            }
                        )
                    }
                }
            }
        } else {
            // Secret Notes Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Teks disensor otomatis sampai Anda mengetuk ikon mata.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        onTouchActivity()
                        editingNote = null
                        showNoteDialog = true
                    },
                    modifier = Modifier.testTag("vault_add_secret_note_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Catatan")
                }
            }

            if (secretNotes.isEmpty()) {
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
                                Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text("Belum ada catatan rahasia", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Simpan kode loker, nomor registrasi, atau catatan pribadi sensitif dengan tampilan tersensor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(secretNotes, key = { it.id }) { note ->
                        val isRevealed = revealedNoteIds[note.id] == true
                        Card(
                            modifier = Modifier.fillMaxWidth(),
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
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium)
                                        MonoMetaText(text = note.category)
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                onTouchActivity()
                                                revealedNoteIds[note.id] = !isRevealed
                                            },
                                            modifier = Modifier.testTag("secret_note_toggle_${note.id}")
                                        ) {
                                            Icon(
                                                imageVector = if (isRevealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (isRevealed) "Sensor teks" else "Tampilkan teks"
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onTouchActivity()
                                                clipboard.setText(AnnotatedString(note.content))
                                                onShowMessage("Isi \"${note.title}\" disalin ke clipboard.")
                                            },
                                            modifier = Modifier.testTag("secret_note_copy_${note.id}")
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Salin catatan rahasia")
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isRevealed) {
                                            note.content
                                        } else {
                                            "••••••••••••••••••••••••\n••••••••••••••••••"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                                        color = if (isRevealed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = {
                                        onTouchActivity()
                                        editingNote = note
                                        showNoteDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit")
                                    }
                                    TextButton(onClick = {
                                        onTouchActivity()
                                        deletingNote = note
                                    }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hapus", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingPickedPhotoUri != null) {
        AddVaultPhotoDialog(
            selectedUri = pendingPickedPhotoUri,
            onDismiss = onClearPendingPickedPhoto,
            onConfirm = { title, cat, expiry, note ->
                onAddVaultPhoto(pendingPickedPhotoUri, title, cat, expiry, note)
                onClearPendingPickedPhoto()
            }
        )
    }

    if (previewPhoto != null) {
        VaultPhotoPreviewDialog(
            photo = previewPhoto,
            photoFile = onResolvePhotoFile(previewPhoto.fileName),
            onDismiss = { previewPhotoId = null },
            onExtractText = onExtractPhotoText,
            onDownload = onDownloadPhoto,
            onDelete = onDeletePhoto,
            onCopiedText = { onShowMessage("Teks hasil ekstraksi disalin.") }
        )
    }

    if (showNoteDialog) {
        SecretNoteEditorDialog(
            existingNote = editingNote,
            onDismiss = { showNoteDialog = false },
            onSave = onSaveSecretNote
        )
    }

    deletingNote?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingNote = null },
            title = { Text("Hapus Catatan Rahasia?") },
            text = { Text("Catatan \"${target.title}\" akan dihapus permanen dari brankas.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteSecretNote(target)
                    deletingNote = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deletingNote = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun VaultPhotoGridCard(
    photo: VaultPhotoEntity,
    file: File?,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (file != null && file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = photo.photoCategory.label,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = photo.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (photo.expiryDateMillis != null) {
                    MonoMetaText(
                        text = "Exp: ${ZanellFormatters.formatDate(photo.expiryDateMillis)}",
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    MonoMetaText(text = ZanellFormatters.formatBytes(photo.sizeBytes))
                }
            }
        }
    }
}

@Composable
private fun VaultPinLockView(
    isDefaultPin: Boolean,
    pinError: String?,
    onClearError: () -> Unit,
    onUnlock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var enteredPin by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_shield_1796991796764),
                contentDescription = stringResource(R.string.cd_vault_shield),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
            )

            Text("Brankas Pribadi Terkunci", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Masukkan PIN 4–6 digit untuk membuka galeri dokumen penting & catatan rahasia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (isDefaultPin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "PIN default awal: 123456 (segera ganti di Pengaturan)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // PIN Dot Indicator (up to 6 digits)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                repeat(6) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }

            if (pinError != null) {
                Text(
                    text = pinError,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // Custom Numeric Keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        row.forEach { key ->
                            Surface(
                                onClick = {
                                    onClearError()
                                    when (key) {
                                        "C" -> enteredPin = ""
                                        "DEL" -> if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                        else -> if (enteredPin.length < 6) {
                                            enteredPin += key
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(66.dp)
                                    .testTag("pin_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = "Hapus digit",
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { onUnlock(enteredPin) },
                enabled = enteredPin.length in 4..6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("vault_unlock_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Buka Brankas")
            }
        }
    }
}
