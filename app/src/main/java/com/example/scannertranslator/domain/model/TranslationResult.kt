package com.example.scannertranslator.domain.model

enum class TranslationOrigin {
    NETWORK,
    CACHE,
    OFFLINE
}

data class TranslationResult(
    val text: String,
    val sourceLanguage: Language,
    val origin: TranslationOrigin = TranslationOrigin.NETWORK
)
