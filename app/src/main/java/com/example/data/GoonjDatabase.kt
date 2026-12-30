package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        VoicePinEntity::class,
        VoiceReplyEntity::class,
        NotificationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class GoonjDatabase : RoomDatabase() {
    abstract fun goonjDao(): GoonjDao

    companion object {
        @Volatile
        private var INSTANCE: GoonjDatabase? = null

        fun getInstance(context: Context): GoonjDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GoonjDatabase::class.java,
                    "goonj_radar.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
