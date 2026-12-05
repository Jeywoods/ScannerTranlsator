package com.example.scannertranslator.data.ocr

import android.content.Context
import android.net.Uri
import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.detectLanguageTag
import com.example.scannertranslator.domain.model.BlockBounds
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.domain.model.TextBlock
import com.example.scannertranslator.domain.repository.LanguageDetector
import com.example.scannertranslator.domain.repository.OcrEngine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Распознавание текста на устройстве через ML Kit.
 * Модель bundled: лежит в APK и работает в авиарежиме без Play Services.
 */
class MlKitOcrEngine(
    private val context: Context,
    private val languageDetector: LanguageDetector
) : OcrEngine {

    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun recognize(imagePath: String): AppResult<ScanResult> {
        return try {
            val image = withContext(Dispatchers.IO) {
                InputImage.fromFilePath(context, Uri.fromFile(File(imagePath)))
            }
            val recognized = recognizer.processImage(image)
            val blocks = recognized.toDomainBlocks()

            if (recognized.text.isBlank() || blocks.isEmpty()) {
                AppResult.Failure(AppError.NoTextFound)
            } else {
                val languageTag = languageDetector.detect(recognized.text)
                    ?: detectLanguageTag(blocks)
                AppResult.Success(
                    ScanResult(
                        imagePath = imagePath,
                        recognizedText = recognized.text,
                        blocks = blocks,
                        detectedLanguageTag = languageTag
                    )
                )
            }
        } catch (error: Throwable) {
            AppResult.Failure(
                AppError.OcrFailed(error.message ?: "Не удалось распознать текст")
            )
        }
    }
}

private suspend fun TextRecognizer.processImage(image: InputImage): Text =
    suspendCancellableCoroutine { continuation ->
        process(image)
            .addOnSuccessListener { result ->
                if (continuation.isActive) continuation.resume(result)
            }
            .addOnFailureListener { error ->
                if (continuation.isActive) continuation.resumeWithException(error)
            }
            .addOnCanceledListener {
                continuation.cancel()
            }
    }

private fun Text.toDomainBlocks(): List<TextBlock> =
    textBlocks.mapIndexedNotNull { index, block ->
        val content = block.text.trim()
        if (content.isEmpty()) {
            null
        } else {
            val rect = block.boundingBox
            TextBlock(
                id = index,
                text = content,
                bounds = if (rect == null) {
                    BlockBounds(0, 0, 0, 0)
                } else {
                    BlockBounds(rect.left, rect.top, rect.right, rect.bottom)
                },
                languageTag = block.recognizedLanguage
            )
        }
    }
