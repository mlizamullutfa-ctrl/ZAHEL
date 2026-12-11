package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class VaultPhotoCategory(val label: String) {
    IDENTITAS("Identitas"),
    BUKTI_PENTING("Bukti Penting"),
    LAINNYA("Lainnya");

    companion object {
        fun fromString(value: String?): VaultPhotoCategory {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LAINNYA
        }
    }
}

@Entity(tableName = "vault_photos")
data class VaultPhotoEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val category: String = VaultPhotoCategory.LAINNYA.name,
    val expiryDateMillis: Long? = null,
    val note: String = "",
    val fileName: String,
    val sizeBytes: Long = 0L,
    val extractedText: String = "",
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val photoCategory: VaultPhotoCategory
        get() = VaultPhotoCategory.fromString(category)
}

@Entity(tableName = "secret_notes")
data class SecretNoteEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val content: String,
    val category: String = "Pribadi",
    val isSample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
