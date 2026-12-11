package com.example.data

import com.example.data.local.SecretNoteDao
import com.example.data.local.SecretNoteEntity
import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.TaskStatus
import com.example.data.local.VaultFileManager
import com.example.data.local.VaultPhotoCategory
import com.example.data.local.VaultPhotoDao
import com.example.data.local.VaultPhotoEntity
import com.example.data.local.ZanellPreferences
import java.util.concurrent.TimeUnit

class SampleDataSeeder(
    private val taskDao: TaskDao,
    private val secretNoteDao: SecretNoteDao,
    private val vaultPhotoDao: VaultPhotoDao,
    private val vaultFileManager: VaultFileManager,
    private val preferences: ZanellPreferences
) {

    suspend fun seedIfFirstLaunch() {
        preferences.ensureDefaultPinInitialized()
        if (preferences.isSampleSeededOnce()) return

        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)

        val sampleTasks = listOf(
            TaskEntity(
                id = "sample_task_1",
                title = "Proposal Bab 1–3 & Studi Literatur",
                course = "Metodologi Penelitian",
                semester = "Semester 6",
                isArchived = false,
                dueDateMillis = now + 2 * day,
                status = TaskStatus.PROSES.name,
                tags = "Skripsi,Revisi",
                notes = "Fokus perbandingan arsitektur sistem lokal-first dan sinkronisasi offline. Dosen meminta minimal 15 referensi jurnal 5 tahun terakhir (IEEE/ACM), sertakan tabel matriks perbandingan metodologi, rumusan masalah terukur, serta diagram alur penelitian di akhir Bab 3. Link draft: https://docs.kampus.ac.id/draft-bab1-3",
                lecturerFeedback = "Perjelas batasan ruang lingkup dan tambahkan metrik evaluasi performa.",
                grade = "",
                isSample = true,
                createdAt = now - 5 * day,
                updatedAt = now - day
            ),
            TaskEntity(
                id = "sample_task_2",
                title = "Implementasi Normalisasi BCNF & Query Optimasi",
                course = "Basis Data Lanjut",
                semester = "Semester 6",
                isArchived = false,
                dueDateMillis = now + 4 * day,
                status = TaskStatus.BELUM_MULAI.name,
                tags = "Ujian,Kelompok",
                notes = "Kerjakan studi kasus e-commerce 8 entitas bersama tim (Raka & Nadya). Bandingkan EXPLAIN ANALYZE sebelum dan sesudah composite indexing pada tabel transaksi 100 ribu baris.",
                lecturerFeedback = "",
                grade = "",
                isSample = true,
                createdAt = now - 3 * day,
                updatedAt = now - 2 * day
            ),
            TaskEntity(
                id = "sample_task_3",
                title = "Presentasi Audit Usability Aplikasi Mobile",
                course = "Interaksi Manusia & Komputer",
                semester = "Semester 6",
                isArchived = false,
                dueDateMillis = now + 7 * day,
                status = TaskStatus.PROSES.name,
                tags = "Kelompok,Presentasi",
                notes = "Rekap hasil heuristic evaluation Nielsen (10 prinsip) dari 5 responden mahasiswa. Buat slide maksimal 12 halaman + rekomendasi redesign wireframe.",
                lecturerFeedback = "Pastikan metrik System Usability Scale (SUS) dicantumkan.",
                grade = "",
                isSample = true,
                createdAt = now - 6 * day,
                updatedAt = now - day
            ),
            TaskEntity(
                id = "sample_task_4",
                title = "Latihan Soal Kriptografi Simetris & Hashing",
                course = "Keamanan Informasi",
                semester = "Semester 6",
                isArchived = false,
                dueDateMillis = now - 1 * day,
                status = TaskStatus.SELESAI.name,
                tags = "Ujian",
                notes = "Sudah dikumpulkan via LMS. Rangkuman AES-GCM, SHA-256 salt, dan manajemen kunci lokal.",
                lecturerFeedback = "Penjelasan salt & timing-attack sangat baik.",
                grade = "94 / A",
                isSample = true,
                createdAt = now - 10 * day,
                updatedAt = now - day
            ),
            TaskEntity(
                id = "sample_task_5",
                title = "Laporan Akhir Sistem Operasi Linux Scheduler",
                course = "Sistem Operasi",
                semester = "Semester 5",
                isArchived = true,
                dueDateMillis = now - 95 * day,
                status = TaskStatus.SELESAI.name,
                tags = "Laporan,Kelompok",
                notes = "Simulasi CFS vs Round Robin dengan 4 workload berbeda. Arsip lengkap tersimpan.",
                lecturerFeedback = "Analisis latency sangat tajam dan grafik mudah dibaca.",
                grade = "92 / A",
                isSample = true,
                createdAt = now - 110 * day,
                updatedAt = now - 94 * day
            ),
            TaskEntity(
                id = "sample_task_6",
                title = "Proyek Akhir Klasifikasi Citra Daun",
                course = "Pembelajaran Mesin",
                semester = "Semester 5",
                isArchived = true,
                dueDateMillis = now - 82 * day,
                status = TaskStatus.SELESAI.name,
                tags = "Ujian,Skripsi",
                notes = "Akurasi validasi 91.4% menggunakan transfer learning MobileNetV2 dengan augmentasi dataset.",
                lecturerFeedback = "Bagus, bisa dikembangkan menjadi topik skripsi.",
                grade = "95 / A",
                isSample = true,
                createdAt = now - 100 * day,
                updatedAt = now - 80 * day
            )
        )

        val sampleSecretNotes = listOf(
            SecretNoteEntity(
                id = "sample_secret_1",
                title = "Kode Akses Portal Akademik & Wi-Fi Lab",
                content = "NIM: 220511048\nWi-Fi Lab Riset: LabTI-5G / Sandi: Riset2026#Zanell\nKode Loker Perpustakaan: 44-18-09",
                category = "Akademik",
                isSample = true,
                createdAt = now - 4 * day,
                updatedAt = now - 2 * day
            ),
            SecretNoteEntity(
                id = "sample_secret_2",
                title = "Nomor Darurat & Catatan Beasiswa",
                content = "No. Registrasi Beasiswa: BSW-2026-88412\nKontak Koordinator Kemahasiswaan: 0812-0000-1928\nJadwal Verifikasi Berkas: 18 Mei 2026",
                category = "Pribadi",
                isSample = true,
                createdAt = now - 7 * day,
                updatedAt = now - 3 * day
            )
        )

        val ktmImg = vaultFileManager.createSampleDocumentBitmap(
            fileName = "sample_ktm_zanell.jpg",
            header = "KARTU TANDA MAHASISWA",
            subtitle = "UNIVERSITAS TEKNOLOGI NUSANTARA",
            lines = listOf(
                "Nama   : Zanell Pratama",
                "NIM    : 220511048",
                "Prodi  : Teknik Informatika",
                "Berlaku: s/d 31 Agustus 2027"
            ),
            accentColorHex = "#1D5B79"
        )

        val uktImg = vaultFileManager.createSampleDocumentBitmap(
            fileName = "sample_bukti_ukt_zanell.jpg",
            header = "BUKTI PEMBAYARAN UKT",
            subtitle = "SEMESTER GENAP 2025/2026 • LUNAS",
            lines = listOf(
                "No. Ref : INV-UKT-2026-04912",
                "Nama    : Zanell Pratama",
                "Nominal : Rp 4.500.000",
                "Status  : TERVERIFIKASI SISTEM"
            ),
            accentColorHex = "#0F766E"
        )

        val samplePhotos = listOf(
            VaultPhotoEntity(
                id = "sample_photo_1",
                title = "KTM Mahasiswa (Contoh)",
                category = VaultPhotoCategory.IDENTITAS.name,
                expiryDateMillis = now + 260 * day,
                note = "Simpan untuk verifikasi ujian dan peminjaman ruang lab.",
                fileName = ktmImg.fileName,
                sizeBytes = ktmImg.sizeBytes,
                extractedText = "",
                isSample = true,
                createdAt = now - 5 * day
            ),
            VaultPhotoEntity(
                id = "sample_photo_2",
                title = "Bukti Bayar UKT Semester 6 (Contoh)",
                category = VaultPhotoCategory.BUKTI_PENTING.name,
                expiryDateMillis = now + 120 * day,
                note = "Bukti lunas registrasi KRS semester berjalan.",
                fileName = uktImg.fileName,
                sizeBytes = uktImg.sizeBytes,
                extractedText = "",
                isSample = true,
                createdAt = now - 2 * day
            )
        )

        taskDao.upsertTasks(sampleTasks)
        secretNoteDao.upsertNotes(sampleSecretNotes)
        vaultPhotoDao.upsertPhotos(samplePhotos)
        preferences.markSampleSeeded()
    }
}
