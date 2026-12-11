package com.example.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed class AiResult {
    data class Success(val text: String) : AiResult()
    data object MissingApiKey : AiResult()
    data class Error(val message: String) : AiResult()
}

class GeminiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val endpoint =
        "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"

    suspend fun summarizeNotes(
        apiKey: String,
        taskTitle: String,
        course: String,
        rawNotes: String
    ): AiResult {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return AiResult.MissingApiKey
        if (rawNotes.trim().length < 15) {
            return AiResult.Error("Catatan masih terlalu singkat. Tulis catatan minimal beberapa kalimat terlebih dahulu.")
        }

        val prompt = buildString {
            appendLine("Kamu adalah asisten belajar mahasiswa yang rapi dan ringkas.")
            appendLine("Rangkum catatan kuliah berikut dalam Bahasa Indonesia yang jelas menjadi:")
            appendLine("1. Poin Inti (3-6 poin padat)")
            appendLine("2. Istilah/Konsep Kunci (jika ada)")
            appendLine("3. Hal yang Perlu Ditindaklanjuti (jika ada)")
            appendLine("Gunakan format daftar rapi tanpa pembuka bertele-tele.")
            appendLine()
            appendLine("Tugas: $taskTitle")
            appendLine("Mata Kuliah: $course")
            appendLine("Catatan:")
            appendLine(rawNotes.trim())
        }

        return callGeminiText(cleanKey, prompt)
    }

    suspend fun breakDownTask(
        apiKey: String,
        taskTitle: String,
        course: String,
        tags: String,
        notes: String
    ): AiResult {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return AiResult.MissingApiKey
        if (taskTitle.trim().isEmpty()) {
            return AiResult.Error("Isi judul tugas terlebih dahulu agar AI bisa memecah langkah pengerjaannya.")
        }

        val prompt = buildString {
            appendLine("Kamu adalah mentor akademik yang terstruktur.")
            appendLine("Pecah tugas kuliah besar berikut menjadi 5 sampai 7 langkah pengerjaan yang berurutan, realistis, dan bisa langsung dikerjakan dalam Bahasa Indonesia.")
            appendLine("Sertakan estimasi singkat durasi atau fokus tiap langkah. Format menggunakan nomor 1, 2, 3 dst tanpa kata pengantar panjang.")
            appendLine()
            appendLine("Judul Tugas: ${taskTitle.trim()}")
            if (course.isNotBlank()) appendLine("Mata Kuliah: ${course.trim()}")
            if (tags.isNotBlank()) appendLine("Tagar: ${tags.trim()}")
            if (notes.isNotBlank()) {
                appendLine("Catatan/Detail Tambahan:")
                appendLine(notes.trim())
            }
        }

        return callGeminiText(cleanKey, prompt)
    }

    suspend fun extractTextFromImage(
        apiKey: String,
        imageBase64: String,
        documentTitle: String
    ): AiResult {
        val cleanKey = apiKey.trim()
        if (cleanKey.isEmpty()) return AiResult.MissingApiKey
        if (imageBase64.isBlank()) {
            return AiResult.Error("Gambar tidak dapat dibaca untuk ekstraksi teks.")
        }

        val prompt = buildString {
            appendLine("Baca dan ekstrak seluruh teks penting yang terlihat pada gambar dokumen/catatan ini secara akurat.")
            appendLine("Susun hasilnya dengan rapi sesuai struktur dokumen (judul, nomor, tanggal, detail penting) dalam Bahasa Indonesia.")
            appendLine("Jika ada bagian yang buram atau tidak terbaca, tandai dengan [tidak terbaca]. Jangan mengarang data yang tidak ada di gambar.")
            if (documentTitle.isNotBlank()) {
                appendLine("Konteks judul dokumen: $documentTitle")
            }
        }

        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", "image/jpeg")
                        put("data", imageBase64)
                    }
                )
            )
        }
        return executeGenerateContent(cleanKey, parts)
    }

    private suspend fun callGeminiText(apiKey: String, prompt: String): AiResult {
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
        }
        return executeGenerateContent(apiKey, parts)
    }

    private suspend fun executeGenerateContent(apiKey: String, parts: JSONArray): AiResult =
        withContext(Dispatchers.IO) {
            try {
                val payload = JSONObject().apply {
                    put(
                        "contents",
                        JSONArray().put(
                            JSONObject().put("parts", parts)
                        )
                    )
                    put(
                        "generationConfig",
                        JSONObject().apply {
                            put("temperature", 0.3)
                            put("maxOutputTokens", 1200)
                        }
                    )
                }

                val request = Request.Builder()
                    .url(endpoint)
                    .addHeader("x-goog-api-key", apiKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyString = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMessage = runCatching {
                            JSONObject(bodyString).optJSONObject("error")?.optString("message")
                        }.getOrNull()
                        val readable = when (response.code) {
                            400, 401, 403 -> "API Key Gemini tidak valid atau belum memiliki izin. Periksa kembali di Pengaturan."
                            429 -> "Batas pemakaian Gemini API sementara tercapai. Coba lagi beberapa saat."
                            else -> apiMessage ?: "Permintaan AI gagal (kode ${response.code})."
                        }
                        return@withContext AiResult.Error(readable)
                    }

                    val json = JSONObject(bodyString)
                    val candidates = json.optJSONArray("candidates")
                    val firstCandidate = candidates?.optJSONObject(0)
                    val contentParts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")
                    val resultText = buildString {
                        if (contentParts != null) {
                            for (i in 0 until contentParts.length()) {
                                append(contentParts.optJSONObject(i)?.optString("text", "").orEmpty())
                            }
                        }
                    }.trim()

                    if (resultText.isEmpty()) {
                        AiResult.Error("AI tidak menghasilkan teks. Coba ulangi dengan input yang lebih jelas.")
                    } else {
                        AiResult.Success(resultText)
                    }
                }
            } catch (e: Exception) {
                AiResult.Error("Gagal terhubung ke layanan Gemini API. Periksa koneksi internet Anda.")
            }
        }
}
