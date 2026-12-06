package com.example.scannertranslator.core

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed class AppError(val userMessage: String) {
    data object NoTextFound : AppError("На изображении не найден текст")
    data object Network : AppError("Нет соединения с интернетом")
    data object Timeout : AppError("Сервер перевода не ответил вовремя")
    data object RateLimited : AppError("Превышен лимит запросов к сервису перевода")
    data object Unauthorized : AppError("Сервис перевода отклонил ключ API")
    data object ServerError : AppError("Сервис перевода временно недоступен")
    data object EmptyTranslation : AppError("Не удалось получить перевод")
    data object SameLanguage : AppError("Язык оригинала и перевода совпадают")

    class OcrFailed(message: String) : AppError(message)
    class Unknown(message: String) : AppError(message)
}
