package com.example.mazegame.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "records")
data class Record(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timeMillis: Long,   // время прохождения в миллисекундах
    val difficulty: String, // "easy" / "medium" / "hard"
    val wallHits: Int,      // сколько раз коснулся стен
    val date: Long = System.currentTimeMillis()
)