package com.example.scannertranslator.core

/**
 * Режет текст на куски, которые проходят в лимит бесплатного MyMemory.
 * Старается не разрывать строки и предложения.
 */
class TextChunker(private val maxChars: Int = DEFAULT_MAX_CHARS) {

    fun split(text: String): List<String> {
        val normalized = text.trim()
        if (normalized.isEmpty()) return emptyList()

        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        fun flush() {
            if (current.isNotBlank()) {
                chunks += current.toString().trim()
                current.clear()
            }
        }

        normalized.split('\n').forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach

            if (line.length > maxChars) {
                flush()
                chunks += splitLongLine(line)
                return@forEach
            }

            if (current.isEmpty()) {
                current.append(line)
            } else if (current.length + 1 + line.length <= maxChars) {
                current.append('\n').append(line)
            } else {
                flush()
                current.append(line)
            }
        }
        flush()

        return chunks
    }

    private fun splitLongLine(line: String): List<String> {
        val parts = mutableListOf<String>()
        var remaining = line

        while (remaining.length > maxChars) {
            var cut = remaining.lastIndexOf(' ', startIndex = maxChars)
            if (cut <= 0) cut = maxChars
            parts += remaining.substring(0, cut).trim()
            remaining = remaining.substring(cut).trim()
        }
        if (remaining.isNotEmpty()) parts += remaining
        return parts
    }

    companion object {
        const val DEFAULT_MAX_CHARS = 450
    }
}
