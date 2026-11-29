
package com.cricguru.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PracticeSessionDao {

    @Insert
    suspend fun addSession(session: PracticeSession)

    @Query("SELECT * FROM practice_sessions ORDER BY date DESC")
    suspend fun getAllSessions(): List<PracticeSession>

    @Query("SELECT SUM(durationMinutes) FROM practice_sessions")
    suspend fun getTotalPracticeMinutes(): Int?

    @Query("DELETE FROM practice_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Int)
}
