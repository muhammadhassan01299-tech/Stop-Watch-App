package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String, // "STOPWATCH" or "TIMER"
    val title: String,
    val startedAtEpochMs: Long,
    val totalDurationMs: Long,
    val lapCount: Int,
    val fastestLapMs: Long?,
    val slowestLapMs: Long?,
    val averageLapMs: Long?
)

@Entity(
    tableName = "laps",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class LapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: Long,
    val lapNumber: Int,
    val customName: String,
    val lapDurationMs: Long,
    val splitTimeMs: Long
)

data class SessionWithLaps(
    @Embedded val session: SessionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "sessionId"
    )
    val laps: List<LapEntity>
)

@Entity(tableName = "timer_presets")
data class TimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val label: String,
    val durationMs: Long,
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0
)
