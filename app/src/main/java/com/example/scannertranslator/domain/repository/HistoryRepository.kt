package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.domain.model.HistoryItem
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.NewHistoryItem
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeHistory(): Flow<List<HistoryItem>>
    suspend fun add(item: NewHistoryItem): Long
    suspend fun findById(id: Long): HistoryItem?
    suspend fun findIdByImagePath(imagePath: String): Long?
    suspend fun updateTranslation(
        id: Long,
        sourceText: String,
        translatedText: String,
        sourceLanguage: Language,
        targetLanguage: Language
    )
    suspend fun setFavorite(id: Long, favorite: Boolean)
    suspend fun delete(id: Long)
}
