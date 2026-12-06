package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.domain.model.Language

interface TranslationCache {
    suspend fun get(text: String, source: Language, target: Language): String?
    suspend fun put(
        text: String,
        source: Language,
        target: Language,
        translatedText: String
    )
    suspend fun clear()
}
