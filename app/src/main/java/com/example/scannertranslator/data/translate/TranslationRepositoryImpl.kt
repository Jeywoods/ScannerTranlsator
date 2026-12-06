package com.example.scannertranslator.data.translate

import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.TextChunker
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.TranslationResult
import com.example.scannertranslator.domain.repository.TranslationProvider
import com.example.scannertranslator.domain.repository.TranslationRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class TranslationRepositoryImpl(
    private val providers: List<TranslationProvider>,
    private val textChunker: TextChunker = TextChunker()
) : TranslationRepository {

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): AppResult<TranslationResult> {
        val normalized = text.trim()
        if (normalized.isEmpty()) return AppResult.Failure(AppError.NoTextFound)
        if (source.code == target.code) return AppResult.Failure(AppError.SameLanguage)

        val chunks = textChunker.split(normalized)
        if (chunks.isEmpty()) return AppResult.Failure(AppError.NoTextFound)
        if (providers.isEmpty()) return AppResult.Failure(AppError.ServerError)

        var lastError: AppError = AppError.EmptyTranslation

        for (provider in providers) {
            val translatedChunks = mutableListOf<String>()
            var failure: AppError? = null

            for (chunk in chunks) {
                currentCoroutineContext().ensureActive()
                when (val result = provider.translate(chunk, source, target)) {
                    is AppResult.Success -> translatedChunks += result.value
                    is AppResult.Failure -> {
                        failure = result.error
                        break
                    }
                }
            }

            if (failure == null) {
                return AppResult.Success(
                    TranslationResult(
                        text = translatedChunks.joinToString("\n"),
                        sourceLanguage = source
                    )
                )
            }
            lastError = failure
        }

        return AppResult.Failure(lastError)
    }
}
