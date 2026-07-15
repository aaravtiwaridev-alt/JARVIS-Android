package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class Memory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String, // Note, Fact, Reminder, Preference, Custom Command
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)
