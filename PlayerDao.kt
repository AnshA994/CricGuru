
package com.cricguru.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PlayerDao {

    @Query("SELECT * FROM players WHERE id = 1 LIMIT 1")
    suspend fun getPlayer(): Player?

    @Query("""
    SELECT * FROM players
    WHERE LOWER(TRIM(academy)) = LOWER(TRIM(:academyName))
    ORDER BY name ASC
""")
    suspend fun getPlayersByAcademy(academyName: String): List<Player>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePlayer(player: Player)
}
