package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "academies")
data class Academy(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val name: String,
    val location: String,
    val fees: Int,
    val coachingLevel: String,
    val facilities: String,
    val contact: String,
    val description: String,

    // New directory fields
    val address: String? = null,
    val area: String? = null,
    val website: String? = null,
    val ageGroups: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val verificationStatus: String? = "Unverified",
    val source: String? = null
)