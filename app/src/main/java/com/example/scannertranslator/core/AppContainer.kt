package com.example.scannertranslator.core

import android.content.Context
import com.example.scannertranslator.data.lang.MlKitLanguageDetector
import com.example.scannertranslator.data.local.ScanStorage
import com.example.scannertranslator.data.ocr.MlKitOcrEngine
import com.example.scannertranslator.domain.repository.LanguageDetector
import com.example.scannertranslator.domain.repository.OcrEngine

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val scanStorage: ScanStorage = ScanStorage(appContext)

    val scanSessionHolder: ScanSessionHolder = ScanSessionHolder()

    val languageDetector: LanguageDetector = MlKitLanguageDetector()

    val ocrEngine: OcrEngine = MlKitOcrEngine(appContext, languageDetector)
}
