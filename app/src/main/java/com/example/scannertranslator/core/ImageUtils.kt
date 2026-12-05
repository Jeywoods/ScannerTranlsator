package com.example.scannertranslator.core

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy

/**
 * Переводит кадр камеры в вертикальный Bitmap и ограничивает длинную сторону.
 * Ограничение нужно и для OCR, и для экономии памяти: полный кадр 12 Мп
 * занимает десятки мегабайт.
 */
fun ImageProxy.toUprightBitmap(maxSide: Int = DEFAULT_MAX_SIDE): Bitmap {
    val source = toBitmap()
    val rotated = if (imageInfo.rotationDegrees == 0) {
        source
    } else {
        val matrix = Matrix().apply { postRotate(imageInfo.rotationDegrees.toFloat()) }
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true).also {
            if (it !== source) source.recycle()
        }
    }

    val longestSide = maxOf(rotated.width, rotated.height)
    if (longestSide <= maxSide) return rotated

    val scale = maxSide.toFloat() / longestSide
    return Bitmap.createScaledBitmap(
        rotated,
        (rotated.width * scale).toInt(),
        (rotated.height * scale).toInt(),
        true
    ).also {
        if (it !== rotated) rotated.recycle()
    }
}

const val DEFAULT_MAX_SIDE = 1600

/**
 * Уменьшает Bitmap так, чтобы длинная сторона не превышала [maxSide].
 * Возвращает исходный объект, если уменьшение не требуется.
 */
fun Bitmap.scaledToMaxSide(maxSide: Int = DEFAULT_MAX_SIDE): Bitmap {
    val longestSide = maxOf(width, height)
    if (longestSide <= maxSide) return this
    val scale = maxSide.toFloat() / longestSide
    return Bitmap.createScaledBitmap(
        this,
        (width * scale).toInt(),
        (height * scale).toInt(),
        true
    )
}
