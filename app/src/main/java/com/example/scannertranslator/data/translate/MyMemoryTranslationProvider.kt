package com.example.scannertranslator.data.translate

import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.decodeHtmlEntities
import com.example.scannertranslator.data.remote.await
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.repository.TranslationProvider
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request

class MyMemoryTranslationProvider(
    private val client: OkHttpClient,
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val json: Json = DEFAULT_JSON
) : TranslationProvider {

    override suspend fun translate(
        text: String,
        source: Language,
        target: Language
    ): AppResult<String> {
        val url = baseUrl.toHttpUrl().newBuilder()
            .addQueryParameter("q", text)
            .addQueryParameter("langpair", "${source.code}|${target.code}")
            .build()
        val request = Request.Builder().url(url).get().build()

        return try {
            withTimeout(REQUEST_TIMEOUT_MS) {
                client.newCall(request).await().use { response ->
                    parseResponse(
                        status = response.code,
                        body = response.body?.string().orEmpty(),
                        sourceText = text
                    )
                }
            }
        } catch (timeout: TimeoutCancellationException) {
            AppResult.Failure(AppError.Timeout)
        } catch (timeout: SocketTimeoutException) {
            AppResult.Failure(AppError.Timeout)
        } catch (error: IOException) {
            AppResult.Failure(AppError.Network)
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            AppResult.Failure(AppError.Unknown(error.message ?: "Ошибка сервиса перевода"))
        }
    }

    private fun parseResponse(status: Int, body: String, sourceText: String): AppResult<String> {
        when {
            status == 429 -> return AppResult.Failure(AppError.RateLimited)
            status == 401 || status == 403 -> return AppResult.Failure(AppError.Unauthorized)
            status >= 500 -> return AppResult.Failure(AppError.ServerError)
            status !in 200..299 -> {
                return AppResult.Failure(AppError.Unknown("HTTP $status"))
            }
        }

        val payload = try {
            json.decodeFromString<MyMemoryResponse>(body)
        } catch (error: Throwable) {
            return AppResult.Failure(AppError.Unknown("Некорректный ответ сервиса перевода"))
        }

        if (payload.quotaFinished == true) return AppResult.Failure(AppError.RateLimited)

        val translated = payload.responseData?.translatedText
            ?.let(::decodeHtmlEntities)
            ?.trim()
            .orEmpty()

        if (translated.isBlank()) return AppResult.Failure(AppError.EmptyTranslation)
        if (translated.contains("MYMEMORY WARNING", ignoreCase = true)) {
            return AppResult.Failure(AppError.RateLimited)
        }
        if (translated.equals(sourceText.trim(), ignoreCase = true)) {
            return AppResult.Failure(AppError.EmptyTranslation)
        }
        return AppResult.Success(translated)
    }

    @Serializable
    private data class MyMemoryResponse(
        val responseData: MyMemoryData? = null,
        val responseStatus: Int? = null,
        val quotaFinished: Boolean? = null
    )

    @Serializable
    private data class MyMemoryData(
        val translatedText: String? = null
    )

    companion object {
        const val DEFAULT_BASE_URL = "https://api.mymemory.translated.net/get"
        private const val REQUEST_TIMEOUT_MS = 25_000L
        private val DEFAULT_JSON = Json { ignoreUnknownKeys = true }
    }
}
