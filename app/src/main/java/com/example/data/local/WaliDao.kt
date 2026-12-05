package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WaliDao {

    @Transaction
    @Query("SELECT * FROM sessions ORDER BY startedAtEpochMs DESC")
    fun observeAllSessionsWithLaps(): Flow<List<SessionWithLaps>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT s.* FROM sessions s
        LEFT JOIN laps l ON s.id = l.sessionId
        WHERE s.title LIKE '%' || :query || '%'
           OR l.customName LIKE '%' || :query || '%'
        ORDER BY s.startedAtEpochMs DESC
        """
    )
    fun searchSessionsWithLaps(query: String): Flow<List<SessionWithLaps>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLaps(laps: List<LapEntity>)

    @Transaction
    suspend fun insertSessionWithLaps(session: SessionEntity, laps: List<LapEntity>): Long {
        val sessionId = insertSession(session)
        if (laps.isNotEmpty()) {
            insertLaps(laps.map { it.copy(sessionId = sessionId) })
        }
        return sessionId
    }

    @Query("UPDATE laps SET customName = :customName WHERE id = :lapId")
    suspend fun updateLapName(lapId: Long, customName: String)

    @Query("UPDATE sessions SET title = :title WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, title: String)

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSessionById(sessionId: Long)

    @Query("DELETE FROM sessions")
    suspend fun deleteAllSessions()

    @Query("SELECT * FROM timer_presets ORDER BY isFavorite DESC, sortOrder ASC, durationMs ASC")
    fun observePresets(): Flow<List<TimerPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: TimerPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPresets(presets: List<TimerPresetEntity>)

    @Query("UPDATE timer_presets SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updatePresetFavorite(id: Long, isFavorite: Boolean)

    @Query("DELETE FROM timer_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)

    @Query("SELECT COUNT(*) FROM timer_presets")
    suspend fun getPresetCount(): Int
}
