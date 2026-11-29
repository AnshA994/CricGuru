package com.cricguru.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "players")
data class Player(
    @PrimaryKey
    val id: Int = 1,
    val name: String,
    val age: String,
    val location: String,
    val role: String,
    val battingStyle: String,
    val bowlingStyle: String,
    val level: String,
    val academy: String = ""
)