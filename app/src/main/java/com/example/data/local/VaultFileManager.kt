package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedVaultImage(
    val fileName: String,
    val sizeBytes: Long
)

data class StorageStats(
    val databaseBytes: Long,
    val vaultPhotosBytes: Long,
    val totalBytes: Long,
    val photoCount: Int
)

class VaultFileManager(private val context: Context) {

    private val vaultDir: File
        get() = File(context.filesDir, "vault_photos").apply {
            if (!exists()) mkdirs()
        }

    fun resolveSafeFile(fileName: String): File? {
        if (fileName.isBlank() || fileName.contains("/") || fileName.contains("\\") || fileName.contains("..")) {
            return null
        }
        val baseCanonical = vaultDir.canonicalPath + File.separator
        val candidate = File(vaultDir, fileName)
        if (!candidate.canonicalPath.startsWith(baseCanonical)) {
            return null
        }
        return candidate
    }

    suspend fun importAndCompressImage(uri: Uri): Result<SavedVaultImage> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalStateException("Gagal membaca gambar dari perangkat.")

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOptions)

            val maxDimension = 1280
            var sampleSize = 1
            val longest = max(boundsOptions.outWidth, boundsOptions.outHeight)
            while (longest / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOptions)
                ?: throw IllegalStateException("Format gambar tidak didukung.")

            val scaled = scaleBitmapIfNeeded(decoded, maxDimension)
            if (scaled !== decoded) {
                decoded.recycle()
            }

            val fileName = "vp_${UUID.randomUUID()}.jpg"
            val outFile = resolveSafeFile(fileName)
                ?: throw IllegalStateException("Gagal membuat lokasi file aman.")

            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, fos)
            }
            scaled.recycle()

            SavedVaultImage(fileName = fileName, sizeBytes = outFile.length())
        }
    }

    suspend fun saveBase64Image(base64Data: String, preferredFileName: String? = null): SavedVaultImage? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                val safeName = if (preferredFileName != null &&
                    preferredFileName.matches(Regex("^[a-zA-Z0-9._-]+\\.(jpg|jpeg|png)$"))
                ) {
                    preferredFileName
                } else {
                    "vp_${UUID.randomUUID()}.jpg"
                }
                val file = resolveSafeFile(safeName) ?: return@runCatching null
                FileOutputStream(file).use { it.write(bytes) }
                SavedVaultImage(fileName = safeName, sizeBytes = file.length())
            }.getOrNull()
        }

    suspend fun readImageBase64(fileName: String): String? = withContext(Dispatchers.IO) {
        val file = resolveSafeFile(fileName) ?: return@withContext null
        if (!file.exists()) return@withContext null
        runCatching {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        }.getOrNull()
    }

    suspend fun exportImageToUri(fileName: String, destinationUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val src = resolveSafeFile(fileName)
                    ?: throw IllegalStateException("File gambar tidak valid.")
                if (!src.exists()) throw IllegalStateException("File gambar tidak ditemukan.")
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Gagal membuka tujuan penyimpanan.")
                Unit
            }
        }

    suspend fun deleteImageFile(fileName: String) = withContext(Dispatchers.IO) {
        resolveSafeFile(fileName)?.let { file ->
            if (file.exists()) file.delete()
        }
    }

    suspend fun deleteAllVaultFiles() = withContext(Dispatchers.IO) {
        vaultDir.listFiles()?.forEach { it.delete() }
    }

    suspend fun calculateStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dbFile = context.getDatabasePath(ZanellDatabase.DB_NAME)
        val dbWal = File(dbFile.path + "-wal")
        val dbShm = File(dbFile.path + "-shm")
        val dbBytes = (if (dbFile.exists()) dbFile.length() else 0L) +
            (if (dbWal.exists()) dbWal.length() else 0L) +
            (if (dbShm.exists()) dbShm.length() else 0L)

        val photoFiles = vaultDir.listFiles()?.filter { it.isFile } ?: emptyList()
        val photoBytes = photoFiles.sumOf { it.length() }

        StorageStats(
            databaseBytes = dbBytes,
            vaultPhotosBytes = photoBytes,
            totalBytes = dbBytes + photoBytes,
            photoCount = photoFiles.size
        )
    }

    suspend fun createSampleDocumentBitmap(
        fileName: String,
        header: String,
        subtitle: String,
        lines: List<String>,
        accentColorHex: String
    ): SavedVaultImage = withContext(Dispatchers.IO) {
        val width = 960
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#13293D"),
                Color.parseColor(accentColorHex),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Inner card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
        }
        val cardRect = RectF(56f, 56f, width - 56f, height - 56f)
        canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)

        // Top stripe
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(accentColorHex)
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, 152f), 28f, 28f, stripePaint)
        canvas.drawRect(56f, 120f, width - 56f, 152f, stripePaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(header, 96f, 118f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(subtitle, 96f, 210f, subPaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 27f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        var y = 274f
        lines.forEach { line ->
            canvas.drawText(line, 96f, y, linePaint)
            y += 52f
        }

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 20f
        }
        canvas.drawText("DATA CONTOH ZANELL • BISA DIHAPUS DI PENGATURAN", 96f, height - 92f, badgePaint)

        val outFile = resolveSafeFile(fileName)
            ?: throw IllegalStateException("Nama file contoh tidak valid.")
        val baos = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
        bitmap.recycle()
        val bytes = baos.toByteArray()
        FileOutputStream(outFile).use { it.write(bytes) }
        SavedVaultImage(fileName = fileName, sizeBytes = outFile.length())
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
