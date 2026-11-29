package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "practice_plans")
data class PracticePlan(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val activity: String,
    val plannedDate: Long,
    val durationMinutes: Int,
    val isCompleted: Boolean = false,
    val notes: String = ""
)

data class AcademyPracticeSession(
    val id: String = "",
    val academy: String = "",
    val coachId: String = "",
    val ownerUid: String = "",
    val sessionType: String = "PERSONAL",
    val coachName: String = "",
    val title: String = "",
    val activity: String = "",
    val plannedDate: Long = 0L,
    val durationMinutes: Int = 0,
    val notes: String = "",
    val presentPlayerIds: List<String> = emptyList(),
    val isCancelled: Boolean = false,
    val isCompleted: Boolean = false
)