package com.example.scannertranslator.data.lang

import com.example.scannertranslator.domain.repository.LanguageDetector
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.languageid.LanguageIdentifier
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Определение языка на устройстве через ML Kit Language ID.
 * Модель bundled и работает без сети.
 */
class MlKitLanguageDetector : LanguageDetector {

    private val identifier: LanguageIdentifier = LanguageIdentification.getClient()

    override suspend fun detect(text: String): String? {
        if (text.isBlank()) return null

        return suspendCancellableCoroutine { continuation ->
            identifier.identifyLanguage(text)
                .addOnSuccessListener { code ->
                    if (continuation.isActive) {
                        continuation.resume(code.takeIf { it != UNDETERMINED })
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
                .addOnCanceledListener {
                    continuation.cancel()
                }
        }
    }

    private companion object {
        const val UNDETERMINED = "und"
    }
}
