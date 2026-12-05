package com.example.scannertranslator.domain.repository

interface LanguageDetector {
    /** Возвращает BCP-47 код языка или null, если язык не определён. */
    suspend fun detect(text: String): String?
}
