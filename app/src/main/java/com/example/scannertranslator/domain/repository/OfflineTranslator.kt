package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.domain.model.Language

interface OfflineTranslator {
    /** Возвращает null, если пара не поддерживается или текст не удалось перевести. */
    suspend fun translate(text: String, source: Language, target: Language): String?
}
