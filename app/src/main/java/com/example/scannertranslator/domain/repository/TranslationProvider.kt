package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.domain.model.Language

interface TranslationProvider {
    suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): AppResult<String>
}
