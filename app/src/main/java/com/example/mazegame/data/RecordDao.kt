package com.example.mazegame.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordDao {

    @Insert
    suspend fun insert(record: Record)

    // Топ-10 лучших времён для выбранной сложности
    @Query("SELECT * FROM records WHERE difficulty = :diff ORDER BY timeMillis ASC LIMIT 10")
    fun getTopByDifficulty(diff: String): Flow<List<Record>>

    @Query("DELETE FROM records")
    suspend fun clearAll()
}