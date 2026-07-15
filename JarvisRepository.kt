package com.example.data

import kotlinx.coroutines.flow.Flow

class JarvisRepository(
    private val memoryDao: MemoryDao,
    private val commandHistoryDao: CommandHistoryDao
) {
    val allMemories: Flow<List<Memory>> = memoryDao.getAllMemories()
    val allHistory: Flow<List<CommandHistory>> = commandHistoryDao.getAllHistory()

    suspend fun insertMemory(memory: Memory) {
        memoryDao.insertMemory(memory)
    }

    suspend fun deleteMemory(id: Int) {
        memoryDao.deleteMemoryById(id)
    }

    suspend fun deleteAllMemories() {
        memoryDao.deleteAllMemories()
    }

    suspend fun insertHistory(history: CommandHistory) {
        commandHistoryDao.insertHistory(history)
    }

    suspend fun deleteHistory(id: Int) {
        commandHistoryDao.deleteHistoryById(id)
    }

    suspend fun deleteAllHistory() {
        commandHistoryDao.deleteAllHistory()
    }
}
