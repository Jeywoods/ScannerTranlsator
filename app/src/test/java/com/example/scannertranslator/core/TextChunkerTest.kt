package com.example.scannertranslator.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextChunkerTest {

    private val chunker = TextChunker(maxChars = 20)

    @Test
    fun `короткий текст остаётся одним куском`() {
        assertEquals(listOf("Hello"), chunker.split("Hello"))
    }

    @Test
    fun `длинная строка режется по словам и не теряет текст`() {
        val text = "one two three four five six seven"
        val chunks = chunker.split(text)

        assertTrue(chunks.size > 1)
        assertTrue(chunks.all { it.length <= 20 })
        assertEquals(text, chunks.joinToString(" "))
    }

    @Test
    fun `строки собираются в один кусок, если помещаются`() {
        assertEquals(listOf("one\ntwo\nthree"), chunker.split("one\ntwo\nthree"))
    }

    @Test
    fun `пустой текст не даёт кусков`() {
        assertTrue(chunker.split("  \n \n ").isEmpty())
    }
}
