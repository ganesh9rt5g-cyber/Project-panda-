package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PanduDao {

    // --- Chat Messages ---
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 20): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE timestamp >= :sinceMillis AND timestamp < :untilMillis ORDER BY timestamp ASC")
    suspend fun getMessagesInRange(sinceMillis: Long, untilMillis: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    // --- Memory Facts ---
    @Query("SELECT * FROM memory_facts ORDER BY timestamp DESC")
    fun observeMemoryFacts(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getTopMemoryFacts(limit: Int = 30): List<MemoryFactEntity>

    @Query("SELECT * FROM memory_facts WHERE factKey = :key ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestFactByKey(key: String): MemoryFactEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemoryFact(fact: MemoryFactEntity): Long

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteMemoryFact(id: Long)

    // --- Workspace Files & Notes ---
    @Query("SELECT * FROM workspace_files ORDER BY updatedAt DESC")
    fun observeWorkspaceFiles(): Flow<List<WorkspaceFileEntity>>

    @Query("SELECT * FROM workspace_files WHERE fileName = :name LIMIT 1")
    suspend fun getFileByName(name: String): WorkspaceFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkspaceFile(file: WorkspaceFileEntity): Long

    @Query("DELETE FROM workspace_files WHERE id = :id")
    suspend fun deleteWorkspaceFile(id: Long)

    // --- Reminders ---
    @Query("SELECT * FROM reminders ORDER BY createdAt DESC")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)
}
