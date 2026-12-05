package com.example.scannertranslator.domain

import com.example.scannertranslator.core.detectLanguageTag
import com.example.scannertranslator.domain.model.BlockBounds
import com.example.scannertranslator.domain.model.TextBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguageDetectionTest {

    @Test
    fun `выбирает самый частый язык`() {
        val blocks = listOf(
            block(0, "en"),
            block(1, "de-DE"),
            block(2, "en"),
            block(3, null)
        )

        assertEquals("en", detectLanguageTag(blocks))
    }

    @Test
    fun `нормализует региональные теги`() {
        assertEquals("de", detectLanguageTag(listOf(block(0, "de-DE"))))
    }

    @Test
    fun `возвращает null без языковых тегов`() {
        assertNull(detectLanguageTag(listOf(block(0, null), block(1, " "))))
    }

    private fun block(id: Int, languageTag: String?): TextBlock =
        TextBlock(
            id = id,
            text = "text",
            bounds = BlockBounds(0, 0, 10, 10),
            languageTag = languageTag
        )
}
