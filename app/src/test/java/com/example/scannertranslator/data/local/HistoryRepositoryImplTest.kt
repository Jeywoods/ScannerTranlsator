package com.example.scannertranslator.data.local

import com.example.scannertranslator.data.local.entity.HistoryEntity
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.NewHistoryItem
import com.example.scannertranslator.domain.repository.ThumbnailCreator
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRepositoryImplTest {

    private val dao = FakeHistoryDao()

    @Test
    fun `add создаёт запись с миниатюрой`() = runBlocking {
        val thumbnail = File("thumb_1.jpg")
        val repository = HistoryRepositoryImpl(dao, FakeThumbnailCreator(thumbnail))

        val id = repository.add(
            NewHistoryItem(
                sourceText = "Hello",
                translatedText = "Привет",
                sourceLanguage = Languages.ENGLISH,
                targetLanguage = Languages.RUSSIAN,
                imagePath = "scan.jpg"
            )
        )

        assertEquals(1L, id)
        val entity = dao.lastInsert!!
        assertEquals("Hello", entity.sourceText)
        assertEquals("Привет", entity.translatedText)
        assertEquals("en", entity.sourceLang)
        assertEquals("ru", entity.targetLang)
        assertEquals(thumbnail.absolutePath, entity.thumbnailPath)
    }

    @Test
    fun `add использует исходный файл, если миниатюра не создалась`() = runBlocking {
        val repository = HistoryRepositoryImpl(
            dao,
            FakeThumbnailCreator(error = IllegalStateException("no bitmap"))
        )

        repository.add(
            NewHistoryItem(
                sourceText = "Hello",
                translatedText = "Привет",
                sourceLanguage = Languages.ENGLISH,
                targetLanguage = Languages.RUSSIAN,
                imagePath = "scan.jpg"
            )
        )

        assertEquals(File("scan.jpg").absolutePath, dao.lastInsert!!.thumbnailPath)
    }

    @Test
    fun `findById маппит языки и поля`() = runBlocking {
        dao.items.value = listOf(entity(id = 5))
        val repository = HistoryRepositoryImpl(dao, FakeThumbnailCreator(File("thumb.jpg")))

        val item = repository.findById(5)

        assertNotNull(item)
        assertEquals(5L, item!!.id)
        assertEquals(Languages.ENGLISH, item.sourceLanguage)
        assertEquals(Languages.RUSSIAN, item.targetLanguage)
        assertTrue(item.favorite)
    }

    @Test
    fun `updateTranslation передаёт исходный текст и языки`() = runBlocking {
        dao.items.value = listOf(entity(id = 5))
        val repository = HistoryRepositoryImpl(dao, FakeThumbnailCreator(File("thumb.jpg")))

        repository.updateTranslation(
            id = 5,
            sourceText = "New source",
            translatedText = "Новый перевод",
            sourceLanguage = Languages.GERMAN,
            targetLanguage = Languages.RUSSIAN
        )

        assertEquals(
            listOf(5L, "New source", "Новый перевод", "de", "ru"),
            dao.lastUpdate
        )
    }

    @Test
    fun `delete удаляет запись и связанные файлы`() = runBlocking {
        val image = File.createTempFile("scan", ".jpg")
        val thumbnail = File.createTempFile("thumb", ".jpg")
        dao.items.value = listOf(
            entity(id = 5, imagePath = image.path, thumbnailPath = thumbnail.path)
        )
        val repository = HistoryRepositoryImpl(dao, FakeThumbnailCreator(thumbnail))

        repository.delete(5)

        assertEquals(5L, dao.deletedId)
        assertFalse(image.exists())
        assertFalse(thumbnail.exists())
    }

    @Test
    fun `delete без записи ничего не делает`() = runBlocking {
        val repository = HistoryRepositoryImpl(dao, FakeThumbnailCreator(File("thumb.jpg")))

        repository.delete(99)

        assertNull(dao.deletedId)
    }

    private fun entity(
        id: Long,
        imagePath: String = "scan.jpg",
        thumbnailPath: String = "thumb.jpg"
    ): HistoryEntity = HistoryEntity(
        id = id,
        createdAt = 1_000L,
        sourceText = "Hello",
        translatedText = "Привет",
        sourceLang = "en",
        targetLang = "ru",
        imagePath = imagePath,
        thumbnailPath = thumbnailPath,
        favorite = true
    )

    private class FakeThumbnailCreator(
        private val file: File? = null,
        private val error: Throwable? = null
    ) : ThumbnailCreator {
        override suspend fun createThumbnail(imagePath: String): File {
            error?.let { throw it }
            return file ?: File("thumb.jpg")
        }
    }

    private class FakeHistoryDao : HistoryDao {
        val items = MutableStateFlow<List<HistoryEntity>>(emptyList())
        var lastInsert: HistoryEntity? = null
        var lastUpdate: List<Any?>? = null
        var deletedId: Long? = null
        private var nextId = 1L

        override fun observeAll(): Flow<List<HistoryEntity>> = items

        override suspend fun findById(id: Long): HistoryEntity? =
            items.value.firstOrNull { it.id == id }

        override suspend fun findByImagePath(imagePath: String): HistoryEntity? =
            items.value.firstOrNull { it.imagePath == imagePath }

        override suspend fun insert(entity: HistoryEntity): Long {
            val id = if (entity.id == 0L) nextId++ else entity.id
            lastInsert = entity.copy(id = id)
            items.value = items.value + lastInsert!!
            return id
        }

        override suspend fun updateTranslation(
            id: Long,
            sourceText: String,
            translatedText: String,
            sourceLang: String,
            targetLang: String
        ) {
            lastUpdate = listOf(id, sourceText, translatedText, sourceLang, targetLang)
            items.value = items.value.map { item ->
                if (item.id == id) {
                    item.copy(
                        sourceText = sourceText,
                        translatedText = translatedText,
                        sourceLang = sourceLang,
                        targetLang = targetLang
                    )
                } else {
                    item
                }
            }
        }

        override suspend fun setFavorite(id: Long, favorite: Boolean) {
            items.value = items.value.map { item ->
                if (item.id == id) item.copy(favorite = favorite) else item
            }
        }

        override suspend fun deleteById(id: Long) {
            deletedId = id
            items.value = items.value.filterNot { it.id == id }
        }
    }
}
