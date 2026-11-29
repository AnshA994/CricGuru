package com.cricguru.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import androidx.room.OnConflictStrategy

@Dao
interface AcademyDao {

    @Insert
    suspend fun addAcademy(academy: Academy)

    @Query("SELECT * FROM academies ORDER BY name ASC")
    suspend fun getAllAcademies(): List<Academy>

    @Query("""
    SELECT * FROM academies
    WHERE location LIKE '%' || :location || '%'
    OR area LIKE '%' || :location || '%'
    ORDER BY name ASC
""")
    suspend fun searchByLocation(location: String): List<Academy>

    @Query("DELETE FROM academies WHERE id = :academyId")
    suspend fun deleteAcademy(academyId: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAcademies(academies: List<Academy>)

    @Query("""
    SELECT EXISTS(
        SELECT 1 FROM academies
        WHERE name = :name
        AND COALESCE(address, '') = COALESCE(:address, '')
    )
""")
    suspend fun academyExists(
        name: String,
        address: String?
    ): Boolean

    @Query("""
    UPDATE academies
    SET latitude = :latitude,
        longitude = :longitude
    WHERE id = :academyId
""")
    suspend fun updateCoordinates(
        academyId: Int,
        latitude: Double,
        longitude: Double
    )
}