package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "study_notes")
data class StudyNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val summary: String = "",
    val category: String = "General",
    val tags: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val aiGenerated: Boolean = false,
    val thinkingTrace: String = "",
    val mediaUrl: String? = null
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deckName: String,
    val question: String,
    val answer: String,
    val difficulty: Int = 1, // 1 = Easy, 2 = Medium, 3 = Hard
    val reviewCount: Int = 0,
    val lastReviewed: Long = 0
)

@Entity(tableName = "generated_media")
data class GeneratedMedia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prompt: String,
    val mediaType: String, // "IMAGE" or "VIDEO"
    val modelName: String,
    val base64Data: String? = null,
    val aspectRatio: String = "1:1",
    val resolution: String = "1K",
    val timestamp: Long = System.currentTimeMillis()
)
