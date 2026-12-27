package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [CustomCommandEntity::class, CommandLogEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FeuDatabase : RoomDatabase() {
    abstract fun feuDao(): FeuDao

    companion object {
        @Volatile
        private var INSTANCE: FeuDatabase? = null

        fun getInstance(context: Context): FeuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FeuDatabase::class.java,
                    "feu_assistant.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
