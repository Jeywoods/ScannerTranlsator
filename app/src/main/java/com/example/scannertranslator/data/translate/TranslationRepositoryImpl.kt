package com.example.scannertranslator.data.translate

import android.util.Log
import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.TextChunker
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.TranslationOrigin
import com.example.scannertranslator.domain.model.TranslationResult
import com.example.scannertranslator.domain.repository.OfflineTranslator
import com.example.scannertranslator.domain.repository.TranslationCache
import com.example.scannertranslator.domain.repository.TranslationProvider
import com.example.scannertranslator.domain.repository.TranslationRepository
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

class TranslationRepositoryImpl(
    private val providers: List<TranslationProvider>,
    private val textChunker: TextChunker = TextChunker(),
    private val cache: TranslationCache? = null,
    private val offlineTranslator: OfflineTranslator? = null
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

        var lastError: AppError = AppError.Network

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
                val translated = translatedChunks.joinToString("\n")
                saveToCache(normalized, source, target, translated)
                return AppResult.Success(
                    TranslationResult(
                        text = translated,
                        sourceLanguage = source,
                        origin = TranslationOrigin.NETWORK
                    )
                )
            }
            lastError = failure
        }

        val cached = readFromCache(normalized, source, target)
        if (!cached.isNullOrBlank()) {
            return AppResult.Success(
                TranslationResult(
                    text = cached,
                    sourceLanguage = source,
                    origin = TranslationOrigin.CACHE
                )
            )
        }

        val offline = readFromOffline(normalized, source, target)
        if (!offline.isNullOrBlank()) {
            return AppResult.Success(
                TranslationResult(
                    text = offline,
                    sourceLanguage = source,
                    origin = TranslationOrigin.OFFLINE
                )
            )
        }

        return AppResult.Failure(lastError)
    }

    private suspend fun saveToCache(
        text: String,
        source: Language,
        target: Language,
        translatedText: String
    ) {
        try {
            cache?.put(text, source, target, translatedText)
        } catch (error: Throwable) {
            Log.e(TAG, "Не удалось сохранить перевод в кеш", error)
        }
    }

    private suspend fun readFromCache(
        text: String,
        source: Language,
        target: Language
    ): String? = try {
        cache?.get(text, source, target)
    } catch (error: Throwable) {
        Log.e(TAG, "Не удалось прочитать кеш переводов", error)
        null
    }

    private suspend fun readFromOffline(
        text: String,
        source: Language,
        target: Language
    ): String? = try {
        offlineTranslator?.translate(text, source, target)
    } catch (error: Throwable) {
        Log.e(TAG, "Не удалось использовать офлайн-словарь", error)
        null
    }

    private companion object {
        const val TAG = "TranslationRepository"
    }
}
