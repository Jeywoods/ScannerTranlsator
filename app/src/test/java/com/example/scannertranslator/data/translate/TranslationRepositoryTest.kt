package com.example.scannertranslator.data.translate

import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.TextChunker
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.repository.TranslationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationRepositoryTest {

    @Test
    fun `не переводит совпадающие языки`() = runBlocking {
        val provider = FakeProvider(AppResult.Success("x"))
        val repository = TranslationRepositoryImpl(listOf(provider))

        val result = repository.translate("Hello", Languages.ENGLISH, Languages.ENGLISH)

        assertEquals(AppError.SameLanguage, (result as AppResult.Failure).error)
        assertEquals(0, provider.calls)
    }

    @Test
    fun `переходит к следующему провайдеру при ошибке`() = runBlocking {
        val failing = FakeProvider(AppResult.Failure(AppError.Network))
        val working = FakeProvider(AppResult.Success("Привет"))
        val repository = TranslationRepositoryImpl(listOf(failing, working))

        val result = repository.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertTrue(result is AppResult.Success)
        assertEquals(1, failing.calls)
        assertEquals(1, working.calls)
    }

    @Test
    fun `режет длинный текст на куски в пределах лимита`() = runBlocking {
        val provider = RecordingProvider()
        val repository = TranslationRepositoryImpl(listOf(provider))

        val text = (1..100).joinToString(" ") { "word$it" }
        val result = repository.translate(text, Languages.ENGLISH, Languages.RUSSIAN)

        assertTrue(result is AppResult.Success)
        assertTrue(provider.texts.size > 1)
        assertTrue(provider.texts.all { it.length <= TextChunker.DEFAULT_MAX_CHARS })
    }

    private class FakeProvider(private val result: AppResult<String>) : TranslationProvider {
        var calls = 0

        override suspend fun translate(
            text: String,
            source: Language,
            target: Language
        ): AppResult<String> {
            calls++
            return result
        }
    }

    private class RecordingProvider : TranslationProvider {
        val texts = mutableListOf<String>()

        override suspend fun translate(
            text: String,
            source: Language,
            target: Language
        ): AppResult<String> {
            texts += text
            return AppResult.Success("перевод")
        }
    }
}
