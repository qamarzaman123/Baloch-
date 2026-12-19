package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_logs")
data class CommandLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val spokenText: String,
    val actionText: String,
    val category: String,
    val success: Boolean,
    val timestampMs: Long
)
