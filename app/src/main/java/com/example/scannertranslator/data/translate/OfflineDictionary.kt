package com.example.scannertranslator.data.translate

import android.content.Context
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.repository.OfflineTranslator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private const val ASSET_NAME = "en_ru_basic.json"
private const val ENGLISH = "en"
private const val RUSSIAN = "ru"
private val NON_WORD = Regex("[^a-z0-9\\s]")
private val WHITESPACE = Regex("\\s+")
private val DEFAULT_JSON = Json { ignoreUnknownKeys = true }

/**
 * Простой офлайн-словарь EN→RU. Сначала ищет фразу целиком,
 * затем переводит по словам. Результат считается приблизительным.
 */
class OfflineDictionary private constructor(
    private val entriesProvider: () -> Map<String, String>
) : OfflineTranslator {

    constructor(context: Context) : this({
        val raw = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        DEFAULT_JSON.decodeFromString<Map<String, String>>(raw)
    })

    constructor(entries: Map<String, String>) : this({ entries })

    private val entries: Map<String, String> by lazy(entriesProvider)

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): String? = withContext(Dispatchers.Default) {
        if (source.code != ENGLISH || target.code != RUSSIAN) return@withContext null

        var hits = 0
        val translatedLines = text.split('\n').map { line ->
            val normalized = normalize(line)
            if (normalized.isEmpty()) return@map line

            entries[normalized]?.let { phrase ->
                hits++
                return@map phrase
            }

            val tokens = normalized.split(' ').filter { it.isNotEmpty() }
            tokens.map { token ->
                val translated = entries[token]
                if (translated != null) {
                    hits++
                    translated
                } else {
                    token
                }
            }.joinToString(" ")
        }

        if (hits == 0) null else translatedLines.joinToString("\n")
    }

    private fun normalize(line: String): String =
        line.lowercase()
            .replace(NON_WORD, " ")
            .replace(WHITESPACE, " ")
            .trim()
}
