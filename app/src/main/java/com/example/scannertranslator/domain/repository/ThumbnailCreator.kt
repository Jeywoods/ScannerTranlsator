package com.example.scannertranslator.domain.repository

import java.io.File

interface ThumbnailCreator {
    suspend fun createThumbnail(imagePath: String): File
}
