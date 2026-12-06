package com.example.scannertranslator.core

import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlEntitiesTest {

    @Test
    fun `декодирует основные сущности`() {
        assertEquals(
            "\"Привет\" & <b>",
            decodeHtmlEntities("&quot;Привет&quot; &amp; &lt;b&gt;")
        )
    }

    @Test
    fun `не декодирует строку дважды`() {
        assertEquals("&quot;", decodeHtmlEntities("&amp;quot;"))
    }
}
