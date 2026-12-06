package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.TranslationResult

interface TranslationRepository {
    suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): AppResult<TranslationResult>
}
