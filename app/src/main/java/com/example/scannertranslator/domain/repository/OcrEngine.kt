package com.example.scannertranslator.domain.repository

import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.domain.model.ScanResult

interface OcrEngine {
    suspend fun recognize(imagePath: String): AppResult<ScanResult>
}
