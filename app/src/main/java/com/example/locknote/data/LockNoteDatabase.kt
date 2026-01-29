package com.example.locknote.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.util.Date

@Database(entities = [Note::class, Task::class, SecureImage::class], version = 8, exportSchema = false)
@TypeConverters(Converters::class)
abstract class LockNoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun secureImageDao(): SecureImageDao

    companion object {
        @Volatile
        private var INSTANCE: LockNoteDatabase? = null

        fun getDatabase(context: Context): LockNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LockNoteDatabase::class.java,
                    "locknote_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
