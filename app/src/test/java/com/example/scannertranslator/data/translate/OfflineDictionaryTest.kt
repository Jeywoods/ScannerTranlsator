package com.example.scannertranslator.data.translate

import com.example.scannertranslator.domain.model.Languages
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineDictionaryTest {

    private val dictionary = OfflineDictionary(
        mapOf(
            "hello" to "привет",
            "world" to "мир",
            "hello world" to "привет, мир",
            "open" to "открыто",
            "daily" to "ежедневно",
            "from" to "с",
            "am" to "утра",
            "grilled chicken with rice" to "курица на гриле с рисом"
        )
    )

    @Test
    fun `фраза имеет приоритет над отдельными словами`() = runBlocking {
        assertEquals(
            "привет, мир",
            dictionary.translate("Hello, world!", Languages.ENGLISH, Languages.RUSSIAN)
        )
    }

    @Test
    fun `переводит по словам и сохраняет числа`() = runBlocking {
        assertEquals(
            "открыто ежедневно с 9 утра",
            dictionary.translate("Open daily from 9 am", Languages.ENGLISH, Languages.RUSSIAN)
        )
    }

    @Test
    fun `переводит фразу из меню`() = runBlocking {
        assertEquals(
            "курица на гриле с рисом",
            dictionary.translate(
                "Grilled chicken with rice",
                Languages.ENGLISH,
                Languages.RUSSIAN
            )
        )
    }

    @Test
    fun `не поддерживает другую языковую пару`() = runBlocking {
        assertNull(dictionary.translate("Hello", Languages.GERMAN, Languages.RUSSIAN))
    }

    @Test
    fun `возвращает null без известных слов`() = runBlocking {
        assertNull(dictionary.translate("xyz", Languages.ENGLISH, Languages.RUSSIAN))
    }

    @Test
    fun `переводит каждую строку отдельно`() = runBlocking {
        assertEquals(
            "привет\nмир",
            dictionary.translate("Hello\nWorld", Languages.ENGLISH, Languages.RUSSIAN)
        )
    }

    @Test
    fun `неизвестные слова оставляет как есть`() = runBlocking {
        assertEquals(
            "привет xyz",
            dictionary.translate("Hello xyz", Languages.ENGLISH, Languages.RUSSIAN)
        )
    }

    @Test
    fun `пустой текст не переводит`() = runBlocking {
        assertNull(dictionary.translate("   ", Languages.ENGLISH, Languages.RUSSIAN))
    }
}
