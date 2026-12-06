package com.example.scannertranslator.data.local

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.scannertranslator.core.DEFAULT_MAX_SIDE
import com.example.scannertranslator.core.scaledToMaxSide
import com.example.scannertranslator.domain.repository.ThumbnailCreator
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val JPEG_QUALITY = 92
private const val THUMB_MAX_SIDE = 240

/**
 * Хранит снимки сканов во внутреннем хранилище приложения.
 * Файлы переживают перезапуск, но не попадают в галерею пользователя.
 */
class ScanStorage(context: Context) : ThumbnailCreator {

    private val contentResolver: ContentResolver = context.contentResolver
    private val scansDir = File(context.filesDir, "scans").apply { mkdirs() }
    private val thumbsDir = File(context.filesDir, "thumbs").apply { mkdirs() }

    suspend fun saveScan(bitmap: Bitmap): File = withContext(Dispatchers.IO) {
        saveBitmap(bitmap)
    }

    /** Делает миниатюру для истории из сохранённого снимка. */
    override suspend fun createThumbnail(imagePath: String): File = withContext(Dispatchers.IO) {
        val source = BitmapFactory.decodeFile(imagePath)
            ?: error("Не удалось прочитать снимок для миниатюры")
        val scaled = source.scaledToMaxSide(THUMB_MAX_SIDE)
        try {
            writeJpeg(thumbsDir, "thumb_", scaled)
        } finally {
            if (scaled !== source) scaled.recycle()
            source.recycle()
        }
    }

    /**
     * Копирует выбранное из галереи изображение во внутреннее хранилище:
     * учитывает EXIF-ориентацию и ограничивает размер, чтобы не держать
     * многомегапиксельные Bitmap в памяти.
     */
    suspend fun importImage(uri: Uri): File = withContext(Dispatchers.IO) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = contentResolver.openInputStream(uri)
            ?: error("Не удалось открыть изображение")
        boundsStream.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }

        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "Выбранный файл не является изображением"
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight)
        }
        val decoded = contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: error("Не удалось прочитать изображение")

        val upright = rotateByExif(decoded, readExifRotation(uri))
        try {
            saveBitmap(upright)
        } finally {
            upright.recycle()
        }
    }

    private fun saveBitmap(bitmap: Bitmap): File {
        val scaled = bitmap.scaledToMaxSide(DEFAULT_MAX_SIDE)
        try {
            return writeJpeg(scansDir, "scan_", scaled)
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun writeJpeg(dir: File, prefix: String, bitmap: Bitmap): File {
        val file = File(dir, "${prefix}${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { output ->
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)) {
                "Не удалось сохранить снимок: ${file.absolutePath}"
            }
        }
        return file
    }

    private fun readExifRotation(uri: Uri): Int {
        val orientation = contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: return 0

        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
        }
    }

    private fun rotateByExif(bitmap: Bitmap, rotationDegrees: Int): Bitmap {
        if (rotationDegrees == 0) return bitmap

        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        return Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        ).also {
            if (it !== bitmap) bitmap.recycle()
        }
    }

    private fun calculateSampleSize(width: Int, height: Int): Int {
        var sampleSize = 1
        while (maxOf(width / sampleSize, height / sampleSize) > DEFAULT_MAX_SIDE * 2) {
            sampleSize *= 2
        }
        return sampleSize
    }
}
