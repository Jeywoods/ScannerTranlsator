package com.example.scannertranslator.core

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

sealed class AppError(val userMessage: String) {
    data object NoTextFound : AppError("На изображении не найден текст")
    class OcrFailed(message: String) : AppError(message)
    class Unknown(message: String) : AppError(message)
}
