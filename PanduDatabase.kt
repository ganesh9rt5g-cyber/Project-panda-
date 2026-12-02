package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryFactEntity::class,
        WorkspaceFileEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PanduDatabase : RoomDatabase() {
    abstract fun panduDao(): PanduDao

    companion object {
        @Volatile
        private var INSTANCE: PanduDatabase? = null

        fun getInstance(context: Context): PanduDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PanduDatabase::class.java,
                    "pandu_mobile_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
