package com.yourname.myapplication.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_results")
data class UserResult(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val scenarioId: String,
    val scenarioTitle: String,
    val score: Int,
    val timestamp: Long = System.currentTimeMillis()
)
