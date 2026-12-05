package com.example.scannertranslator.core

import com.example.scannertranslator.domain.model.TextBlock

/**
 * Выбирает самый частый язык среди распознанных блоков.
 * ML Kit возвращает код языка для каждого блока, но он может быть пустым.
 */
fun detectLanguageTag(blocks: List<TextBlock>): String? =
    blocks.mapNotNull { block ->
        block.languageTag
            ?.trim()
            ?.lowercase()
            ?.substringBefore('-')
            ?.takeIf { it.isNotEmpty() }
    }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
