package com.example.scannertranslator.data.local

import com.example.scannertranslator.data.local.entity.TranslationCacheEntity
import com.example.scannertranslator.domain.model.Languages
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomTranslationCacheTest {

    private val dao = FakeTranslationCacheDao()
    private val cache = RoomTranslationCache(dao)

    @Test
    fun `put нормализует ключ и сохраняет перевод`() = runBlocking {
        cache.put("  Hello   world ", Languages.ENGLISH, Languages.RUSSIAN, "Привет, мир")

        val stored = dao.lastPut!!
        assertEquals("en|ru|Hello world", stored.cacheKey)
        assertEquals("Привет, мир", stored.translatedText)
        assertEquals("en", stored.sourceLang)
        assertEquals("ru", stored.targetLang)
        assertTrue(stored.createdAt > 0)
    }

    @Test
    fun `get передаёт TTL и возвращает перевод`() = runBlocking {
        val now = System.currentTimeMillis()
        dao.entity = TranslationCacheEntity(
            cacheKey = "en|ru|Hello",
            sourceText = "Hello",
            translatedText = "Привет",
            sourceLang = "en",
            targetLang = "ru",
            createdAt = now
        )

        val before = System.currentTimeMillis()
        val result = cache.get("Hello", Languages.ENGLISH, Languages.RUSSIAN)
        val after = System.currentTimeMillis()

        assertEquals("Привет", result)
        val thirtyDays = 30L * 24 * 60 * 60 * 1000
        val minCreatedAt = dao.lastMinCreatedAt!!
        assertTrue(minCreatedAt >= before - thirtyDays - 1_000)
        assertTrue(minCreatedAt <= after - thirtyDays + 1_000)
    }

    @Test
    fun `get возвращает null при промахе`() = runBlocking {
        assertNull(cache.get("Hello", Languages.ENGLISH, Languages.RUSSIAN))
    }

    @Test
    fun `clear очищает кеш`() = runBlocking {
        dao.entity = TranslationCacheEntity(
            cacheKey = "en|ru|Hello",
            sourceText = "Hello",
            translatedText = "Привет",
            sourceLang = "en",
            targetLang = "ru",
            createdAt = System.currentTimeMillis()
        )

        cache.clear()

        assertTrue(dao.cleared)
        assertNull(dao.entity)
    }

    private class FakeTranslationCacheDao : TranslationCacheDao {
        var entity: TranslationCacheEntity? = null
        var lastPut: TranslationCacheEntity? = null
        var lastMinCreatedAt: Long? = null
        var cleared = false

        override suspend fun find(
            cacheKey: String,
            minCreatedAt: Long
        ): TranslationCacheEntity? {
            lastMinCreatedAt = minCreatedAt
            return entity?.takeIf {
                it.cacheKey == cacheKey && it.createdAt >= minCreatedAt
            }
        }

        override suspend fun put(entity: TranslationCacheEntity) {
            lastPut = entity
            this.entity = entity
        }

        override suspend fun clear() {
            cleared = true
            entity = null
        }
    }
}
