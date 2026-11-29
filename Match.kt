
package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo
@Entity(tableName = "matches")
data class Match(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val opponent: String,
    val date: Long = System.currentTimeMillis(),
    val runs: Int,
    val ballsFaced: Int,
    val wickets: Int,
    @ColumnInfo(defaultValue = "0")
    val runsConceded: Int = 0,
    val oversBowled: Double,
    val notes: String = "",
    @ColumnInfo(defaultValue = "'T20'")
    val matchFormat: String = "T20",

    @ColumnInfo(defaultValue = "1")
    val wasOut: Boolean = true

)
