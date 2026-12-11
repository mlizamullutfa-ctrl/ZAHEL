package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        VaultPhotoEntity::class,
        SecretNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ZanellDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun vaultPhotoDao(): VaultPhotoDao
    abstract fun secretNoteDao(): SecretNoteDao

    companion object {
        const val DB_NAME = "zanell_local.db"

        @Volatile
        private var INSTANCE: ZanellDatabase? = null

        fun getInstance(context: Context): ZanellDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZanellDatabase::class.java,
                    DB_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
