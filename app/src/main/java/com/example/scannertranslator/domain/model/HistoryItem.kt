package com.example.scannertranslator.domain.model

data class HistoryItem(
    val id: Long,
    val createdAt: Long,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: Language,
    val targetLanguage: Language,
    val imagePath: String,
    val thumbnailPath: String,
    val favorite: Boolean
)

data class NewHistoryItem(
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: Language,
    val targetLanguage: Language,
    val imagePath: String,
    val createdAt: Long = System.currentTimeMillis()
)
