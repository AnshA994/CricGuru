
package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "practice_sessions")
data class PracticeSession(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val activity: String,
    val durationMinutes: Int,
    val notes: String,
    val date: Long = System.currentTimeMillis()
)
