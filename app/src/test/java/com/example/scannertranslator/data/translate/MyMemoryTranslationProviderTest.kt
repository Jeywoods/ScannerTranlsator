package com.example.scannertranslator.data.translate

import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.domain.model.Languages
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MyMemoryTranslationProviderTest {

    private lateinit var server: MockWebServer
    private lateinit var provider: MyMemoryTranslationProvider

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        provider = MyMemoryTranslationProvider(
            client = OkHttpClient(),
            baseUrl = server.url("/get").toString()
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `возвращает перевод при 200`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"responseData":{"translatedText":"Привет"},"responseStatus":200,"quotaFinished":false}"""
                )
        )

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertTrue(result is AppResult.Success)
        assertEquals("Привет", (result as AppResult.Success).value)
    }

    @Test
    fun `сообщает о лимите при 429`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429))

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals(AppError.RateLimited, (result as AppResult.Failure).error)
    }

    @Test
    fun `сообщает об ошибке сервера при 500`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(500))

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals(AppError.ServerError, (result as AppResult.Failure).error)
    }

    @Test
    fun `сообщает об ошибке ключа при 401 и 403`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(401))
        val unauthorized = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)
        assertEquals(AppError.Unauthorized, (unauthorized as AppResult.Failure).error)

        server.enqueue(MockResponse().setResponseCode(403))
        val forbidden = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)
        assertEquals(AppError.Unauthorized, (forbidden as AppResult.Failure).error)
    }

    @Test
    fun `quotaFinished считается лимитом`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"responseData":{"translatedText":"Привет"},"responseStatus":200,"quotaFinished":true}"""
                )
        )

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals(AppError.RateLimited, (result as AppResult.Failure).error)
    }

    @Test
    fun `некорректный JSON даёт понятную ошибку`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("not json"))

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertTrue((result as AppResult.Failure).error is AppError.Unknown)
    }

    @Test
    fun `передаёт текст и языковую пару в запросе`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"responseData":{"translatedText":"Привет"},"responseStatus":200}"""
                )
        )

        provider.translate("Hello world", Languages.ENGLISH, Languages.RUSSIAN)

        val request = server.takeRequest()
        assertEquals("Hello world", request.requestUrl?.queryParameter("q"))
        assertEquals("en|ru", request.requestUrl?.queryParameter("langpair"))
    }

    @Test
    fun `предупреждение MyMemory считается лимитом`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"responseData":{"translatedText":"MYMEMORY WARNING: YOU USED ALL AVAILABLE FREE TRANSLATIONS FOR TODAY"},"responseStatus":200}"""
                )
        )

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals(AppError.RateLimited, (result as AppResult.Failure).error)
    }

    @Test
    fun `считает непереведённый текст ошибкой`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"responseData":{"translatedText":"Hello"},"responseStatus":200}""")
        )

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals(AppError.EmptyTranslation, (result as AppResult.Failure).error)
    }

    @Test
    fun `декодирует HTML-сущности`() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """{"responseData":{"translatedText":"&quot;Привет&quot; &amp; пока"},"responseStatus":200}"""
                )
        )

        val result = provider.translate("Hello", Languages.ENGLISH, Languages.RUSSIAN)

        assertEquals("\"Привет\" & пока", (result as AppResult.Success).value)
    }
}
