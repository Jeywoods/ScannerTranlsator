package com.example.scannertranslator.domain

import com.example.scannertranslator.domain.model.Languages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguageTest {

    @Test
    fun `fromCode нормализует региональный тег`() {
        assertEquals(Languages.ENGLISH, Languages.fromCode("en-US"))
    }

    @Test
    fun `fromCode игнорирует auto`() {
        assertNull(Languages.fromCode("auto"))
    }

    @Test
    fun `fromCode возвращает null для неизвестного языка`() {
        assertNull(Languages.fromCode("ja"))
    }
}
