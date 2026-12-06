package com.example.scannertranslator.data.local

import android.util.Log
import com.example.scannertranslator.data.local.entity.HistoryEntity
import com.example.scannertranslator.domain.model.HistoryItem
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.NewHistoryItem
import com.example.scannertranslator.domain.repository.HistoryRepository
import com.example.scannertranslator.domain.repository.ThumbnailCreator
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val TAG = "HistoryRepository"

class HistoryRepositoryImpl(
    private val dao: HistoryDao,
    private val thumbnailCreator: ThumbnailCreator
) : HistoryRepository {

    override fun observeHistory(): Flow<List<HistoryItem>> =
        dao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun add(item: NewHistoryItem): Long {
        val thumbnail = runCatching { thumbnailCreator.createThumbnail(item.imagePath) }
            .onFailure { error ->
                Log.e(TAG, "Не удалось создать миниатюру для истории", error)
            }
            .getOrNull()

        val entity = HistoryEntity(
            createdAt = item.createdAt,
            sourceText = item.sourceText,
            translatedText = item.translatedText,
            sourceLang = item.sourceLanguage.code,
            targetLang = item.targetLanguage.code,
            imagePath = item.imagePath,
            thumbnailPath = (thumbnail ?: File(item.imagePath)).absolutePath
        )
        return dao.insert(entity)
    }

    override suspend fun findIdByImagePath(imagePath: String): Long? =
        dao.findByImagePath(imagePath)?.id

    override suspend fun findById(id: Long): HistoryItem? =
        dao.findById(id)?.toDomain()

    override suspend fun updateTranslation(
        id: Long,
        sourceText: String,
        translatedText: String,
        sourceLanguage: Language,
        targetLanguage: Language
    ) {
        dao.updateTranslation(
            id = id,
            sourceText = sourceText,
            translatedText = translatedText,
            sourceLang = sourceLanguage.code,
            targetLang = targetLanguage.code
        )
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) {
        dao.setFavorite(id, favorite)
    }

    override suspend fun delete(id: Long) {
        val entity = dao.findById(id) ?: return
        dao.deleteById(id)
        File(entity.imagePath).delete()
        if (entity.thumbnailPath != entity.imagePath) {
            File(entity.thumbnailPath).delete()
        }
    }

    private fun HistoryEntity.toDomain(): HistoryItem = HistoryItem(
        id = id,
        createdAt = createdAt,
        sourceText = sourceText,
        translatedText = translatedText,
        sourceLanguage = Languages.fromCode(sourceLang)
            ?: Language(sourceLang, sourceLang),
        targetLanguage = Languages.fromCode(targetLang)
            ?: Language(targetLang, targetLang),
        imagePath = imagePath,
        thumbnailPath = thumbnailPath,
        favorite = favorite
    )
}
