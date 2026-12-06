package com.example.scannertranslator.core

/**
 * MyMemory иногда возвращает HTML-сущности вместо символов.
 * &amp; декодируем последним, чтобы не раскодировать строку дважды.
 */
fun decodeHtmlEntities(value: String): String =
    value
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
