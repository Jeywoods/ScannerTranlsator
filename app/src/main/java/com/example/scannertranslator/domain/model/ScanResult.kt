package com.example.scannertranslator.domain.model

data class ScanResult(
    val imagePath: String,
    val recognizedText: String,
    val blocks: List<TextBlock>,
    val detectedLanguageTag: String? = null
)
