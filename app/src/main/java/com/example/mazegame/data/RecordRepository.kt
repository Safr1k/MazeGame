package com.example.mazegame.data

import kotlinx.coroutines.flow.Flow

class RecordRepository(private val dao: RecordDao) {

    fun getTopRecords(difficulty: String): Flow<List<Record>> =
        dao.getTopByDifficulty(difficulty)

    suspend fun save(record: Record) = dao.insert(record)

    suspend fun clear() = dao.clearAll()
}