package com.cricguru.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface MatchDao {

    @Insert
    suspend fun addMatch(match: Match)

    @Query("SELECT * FROM matches ORDER BY date DESC")
    suspend fun getAllMatches(): List<Match>

    @Query("SELECT SUM(runs) FROM matches")
    suspend fun getTotalRuns(): Int?

    @Query("SELECT SUM(wickets) FROM matches")
    suspend fun getTotalWickets(): Int?

    @Query("DELETE FROM matches WHERE id = :matchId")
    suspend fun deleteMatch(matchId: Int)
}