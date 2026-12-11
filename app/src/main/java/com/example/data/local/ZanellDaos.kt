package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY CASE WHEN dueDateMillis IS NULL THEN 1 ELSE 0 END, dueDateMillis ASC, updatedAt DESC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM tasks WHERE isSample = 1")
    suspend fun deleteSampleTasks()

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

@Dao
interface VaultPhotoDao {
    @Query("SELECT * FROM vault_photos ORDER BY createdAt DESC")
    fun observeAllPhotos(): Flow<List<VaultPhotoEntity>>

    @Query("SELECT * FROM vault_photos")
    suspend fun getAllPhotosOnce(): List<VaultPhotoEntity>

    @Query("SELECT * FROM vault_photos WHERE isSample = 1")
    suspend fun getSamplePhotosOnce(): List<VaultPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhoto(photo: VaultPhotoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPhotos(photos: List<VaultPhotoEntity>)

    @Query("DELETE FROM vault_photos WHERE id = :id")
    suspend fun deletePhotoById(id: String)

    @Query("DELETE FROM vault_photos WHERE isSample = 1")
    suspend fun deleteSamplePhotos()

    @Query("DELETE FROM vault_photos")
    suspend fun deleteAllPhotos()
}

@Dao
interface SecretNoteDao {
    @Query("SELECT * FROM secret_notes ORDER BY updatedAt DESC")
    fun observeAllNotes(): Flow<List<SecretNoteEntity>>

    @Query("SELECT * FROM secret_notes")
    suspend fun getAllNotesOnce(): List<SecretNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: SecretNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<SecretNoteEntity>)

    @Query("DELETE FROM secret_notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    @Query("DELETE FROM secret_notes WHERE isSample = 1")
    suspend fun deleteSampleNotes()

    @Query("DELETE FROM secret_notes")
    suspend fun deleteAllNotes()
}
