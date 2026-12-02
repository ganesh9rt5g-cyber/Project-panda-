package com.example.data.local

import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PanduRepository(private val dao: PanduDao) {

    val messages: Flow<List<ChatMessageEntity>> = dao.observeMessages()
    val memoryFacts: Flow<List<MemoryFactEntity>> = dao.observeMemoryFacts()
    val workspaceFiles: Flow<List<WorkspaceFileEntity>> = dao.observeWorkspaceFiles()
    val reminders: Flow<List<ReminderEntity>> = dao.observeReminders()

    suspend fun addMessage(
        role: String,
        content: String,
        providerLabel: String = "",
        emotion: String = "happy",
        attachmentUri: String? = null
    ) {
        dao.insertMessage(
            ChatMessageEntity(
                role = role,
                content = content,
                providerLabel = providerLabel,
                emotion = emotion,
                attachmentUri = attachmentUri
            )
        )
    }

    suspend fun clearChat() = dao.clearMessages()

    suspend fun getRecentChatContext(limit: Int = 12): List<ChatMessageEntity> =
        dao.getRecentMessages(limit).reversed()

    suspend fun getYesterdaysMessages(): List<ChatMessageEntity> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val yesterdayStart = todayStart - 24L * 60L * 60L * 1000L
        return dao.getMessagesInRange(yesterdayStart, todayStart)
    }

    suspend fun rememberFact(key: String, value: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        dao.insertMemoryFact(
            MemoryFactEntity(
                factKey = key,
                factValue = value,
                dateLabel = dateStr
            )
        )
    }

    suspend fun getTopFacts(limit: Int = 20): List<MemoryFactEntity> =
        dao.getTopMemoryFacts(limit)

    suspend fun deleteFact(id: Long) = dao.deleteMemoryFact(id)

    suspend fun saveWorkspaceFile(fileName: String, language: String, content: String): Long {
        val existing = dao.getFileByName(fileName)
        return dao.upsertWorkspaceFile(
            WorkspaceFileEntity(
                id = existing?.id ?: 0L,
                fileName = fileName,
                language = language,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteWorkspaceFile(id: Long) = dao.deleteWorkspaceFile(id)

    suspend fun addReminder(title: String, timeLabel: String): Long =
        dao.insertReminder(ReminderEntity(title = title, timeLabel = timeLabel))

    suspend fun toggleReminder(reminder: ReminderEntity) =
        dao.updateReminder(reminder.copy(isDone = !reminder.isDone))

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)
}
