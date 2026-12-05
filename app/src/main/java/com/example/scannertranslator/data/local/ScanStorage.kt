package com.example.scannertranslator.data.local

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Хранит снимки сканов во внутреннем хранилище приложения.
 * Файлы переживают перезапуск, но не попадают в галерею пользователя.
 */
class ScanStorage(context: Context) {

    private val scansDir = File(context.filesDir, "scans").apply { mkdirs() }

    suspend fun saveScan(bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        val file = File(scansDir, "scan_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                "Не удалось сохранить снимок: ${file.absolutePath}"
            }
        }
        file
    }

    private companion object {
        const val JPEG_QUALITY = 92
    }
}
