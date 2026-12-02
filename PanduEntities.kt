package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user", "assistant", "notice"
    val content: String,
    val providerLabel: String = "",
    val emotion: String = "happy", // "happy", "funny", "excited", "calm", "serious"
    val attachmentUri: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val factKey: String, // e.g., "user_name", "daily_note", "task", "preference"
    val factValue: String,
    val dateLabel: String, // e.g., "2026-12-01"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "workspace_files")
data class WorkspaceFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val language: String, // "html", "python", "kotlin", "note", "script", "bash"
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val timeLabel: String,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
