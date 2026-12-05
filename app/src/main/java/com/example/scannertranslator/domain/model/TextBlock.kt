package com.example.scannertranslator.domain.model

data class TextBlock(
    val id: Int,
    val text: String,
    val bounds: BlockBounds,
    val languageTag: String? = null
)

data class BlockBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
)
