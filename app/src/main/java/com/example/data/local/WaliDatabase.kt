package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SessionEntity::class,
        LapEntity::class,
        TimerPresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WaliDatabase : RoomDatabase() {
    abstract fun waliDao(): WaliDao

    companion object {
        fun create(context: Context): WaliDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                WaliDatabase::class.java,
                "wali_stopwatch.db"
            ).build()
        }

        val defaultPresets = listOf(
            TimerPresetEntity(label = "1m Quick", durationMs = 60_000L, isFavorite = true, sortOrder = 0),
            TimerPresetEntity(label = "3m Sprint", durationMs = 180_000L, isFavorite = false, sortOrder = 1),
            TimerPresetEntity(label = "5m Breath", durationMs = 300_000L, isFavorite = true, sortOrder = 2),
            TimerPresetEntity(label = "10m Focus", durationMs = 600_000L, isFavorite = true, sortOrder = 3),
            TimerPresetEntity(label = "25m Deep Work", durationMs = 1_500_000L, isFavorite = true, sortOrder = 4),
            TimerPresetEntity(label = "45m Training", durationMs = 2_700_000L, isFavorite = false, sortOrder = 5)
        )
    }
}
