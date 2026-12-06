package com.example.scannertranslator.testutil

import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.domain.model.BlockBounds
import com.example.scannertranslator.domain.model.HistoryItem
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.NewHistoryItem
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.domain.model.TextBlock
import com.example.scannertranslator.domain.model.TranslationOrigin
import com.example.scannertranslator.domain.model.TranslationResult
import com.example.scannertranslator.domain.repository.HistoryRepository
import com.example.scannertranslator.domain.repository.TranslationRepository
import com.example.scannertranslator.tts.SpeechSynthesizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

data class UpdateCall(
    val id: Long,
    val sourceText: String,
    val translatedText: String,
    val sourceLanguage: Language,
    val targetLanguage: Language
)

class FakeHistoryRepository : HistoryRepository {

    val items = MutableStateFlow<List<HistoryItem>>(emptyList())
    val added = mutableListOf<NewHistoryItem>()
    val updates = mutableListOf<UpdateCall>()
    val deleted = mutableListOf<Long>()
    var lastFavorite: Pair<Long, Boolean>? = null
    private var nextId = 1L

    override fun observeHistory(): Flow<List<HistoryItem>> = items

    override suspend fun add(item: NewHistoryItem): Long {
        added += item
        val id = nextId++
        items.value = items.value + HistoryItem(
            id = id,
            createdAt = item.createdAt,
            sourceText = item.sourceText,
            translatedText = item.translatedText,
            sourceLanguage = item.sourceLanguage,
            targetLanguage = item.targetLanguage,
            imagePath = item.imagePath,
            thumbnailPath = item.imagePath,
            favorite = false
        )
        return id
    }

    override suspend fun findById(id: Long): HistoryItem? =
        items.value.firstOrNull { it.id == id }

    override suspend fun findIdByImagePath(imagePath: String): Long? =
        items.value.firstOrNull { it.imagePath == imagePath }?.id

    override suspend fun updateTranslation(
        id: Long,
        sourceText: String,
        translatedText: String,
        sourceLanguage: Language,
        targetLanguage: Language
    ) {
        updates += UpdateCall(
            id = id,
            sourceText = sourceText,
            translatedText = translatedText,
            sourceLanguage = sourceLanguage,
            targetLanguage = targetLanguage
        )
        items.value = items.value.map { item ->
            if (item.id == id) {
                item.copy(
                    sourceText = sourceText,
                    translatedText = translatedText,
                    sourceLanguage = sourceLanguage,
                    targetLanguage = targetLanguage
                )
            } else {
                item
            }
        }
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        lastFavorite = id to favorite
        items.value = items.value.map { item ->
            if (item.id == id) item.copy(favorite = favorite) else item
        }
    }

    override suspend fun delete(id: Long) {
        deleted += id
        items.value = items.value.filterNot { it.id == id }
    }
}

class FakeTranslationRepository(
    var handler: suspend (String, Language, Language) -> AppResult<TranslationResult> =
        { text, source, _ ->
            AppResult.Success(
                TranslationResult(
                    text = "перевод: $text",
                    sourceLanguage = source,
                    origin = TranslationOrigin.NETWORK
                )
            )
        }
) : TranslationRepository {

    val calls = mutableListOf<Triple<String, Language, Language>>()

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): AppResult<TranslationResult> {
        calls += Triple(text, source, target)
        return handler(text, source, target)
    }
}

class FakeSpeechSynthesizer : SpeechSynthesizer {

    var spokenText: String? = null
    var spokenLanguage: String? = null
    var stopped = false
    private var messageSink: ((String) -> Unit)? = null

    override fun speak(text: String, languageTag: String, onMessage: (String) -> Unit) {
        spokenText = text
        spokenLanguage = languageTag
        messageSink = onMessage
    }

    override fun stop() {
        stopped = true
    }

    fun emitMessage(message: String) {
        messageSink?.invoke(message)
    }
}

fun sampleScan(text: String = "Hello world"): ScanResult = ScanResult(
    imagePath = "scan.jpg",
    recognizedText = text,
    blocks = listOf(
        TextBlock(
            id = 0,
            text = text,
            bounds = BlockBounds(0, 0, 100, 20),
            languageTag = "en"
        )
    ),
    detectedLanguageTag = "en"
)

fun sampleHistoryItem(
    id: Long = 1,
    favorite: Boolean = false
): HistoryItem = HistoryItem(
    id = id,
    createdAt = 1_000L,
    sourceText = "Hello world",
    translatedText = "Привет, мир",
    sourceLanguage = Languages.ENGLISH,
    targetLanguage = Languages.RUSSIAN,
    imagePath = "scan.jpg",
    thumbnailPath = "thumb.jpg",
    favorite = favorite
)
