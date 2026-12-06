package com.example.scannertranslator.data.local

import com.example.scannertranslator.data.local.entity.TranslationCacheEntity
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.repository.TranslationCache

class RoomTranslationCache(private val dao: TranslationCacheDao) : TranslationCache {

    override suspend fun get(text: String, source: Language, target: Language): String? =
        dao.find(
            cacheKey = cacheKey(text, source, target),
            minCreatedAt = System.currentTimeMillis() - TTL_MS
        )?.translatedText

    override suspend fun put(
        text: String,
        source: Language,
        target: Language,
        translatedText: String
    ) {
        dao.put(
            TranslationCacheEntity(
                cacheKey = cacheKey(text, source, target),
                sourceText = text,
                translatedText = translatedText,
                sourceLang = source.code,
                targetLang = target.code,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun clear() {
        dao.clear()
    }

    private fun cacheKey(text: String, source: Language, target: Language): String {
        val normalized = text.trim().replace(WHITESPACE, " ")
        return "${source.code}|${target.code}|$normalized"
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
        const val TTL_MS = 30L * 24 * 60 * 60 * 1000
    }
}
