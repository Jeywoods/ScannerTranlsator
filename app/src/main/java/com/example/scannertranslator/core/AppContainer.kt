package com.example.scannertranslator.core

import android.content.Context
import com.example.scannertranslator.data.lang.MlKitLanguageDetector
import com.example.scannertranslator.data.local.AppDatabase
import com.example.scannertranslator.data.local.HistoryRepositoryImpl
import com.example.scannertranslator.data.local.RoomTranslationCache
import com.example.scannertranslator.data.local.ScanStorage
import com.example.scannertranslator.data.local.SharedPreferencesOnboardingStore
import com.example.scannertranslator.data.ocr.MlKitOcrEngine
import com.example.scannertranslator.data.remote.HttpClientFactory
import com.example.scannertranslator.data.translate.MyMemoryTranslationProvider
import com.example.scannertranslator.data.translate.OfflineDictionary
import com.example.scannertranslator.data.translate.TranslationRepositoryImpl
import com.example.scannertranslator.domain.repository.HistoryRepository
import com.example.scannertranslator.domain.repository.LanguageDetector
import com.example.scannertranslator.domain.repository.OcrEngine
import com.example.scannertranslator.domain.repository.OfflineTranslator
import com.example.scannertranslator.domain.repository.OnboardingStore
import com.example.scannertranslator.domain.repository.TranslationCache
import com.example.scannertranslator.domain.repository.TranslationProvider
import com.example.scannertranslator.domain.repository.TranslationRepository
import com.example.scannertranslator.tts.TtsController

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val scanStorage: ScanStorage = ScanStorage(appContext)

    private val database = AppDatabase.build(appContext)

    val historyRepository: HistoryRepository =
        HistoryRepositoryImpl(database.historyDao(), scanStorage)

    val translationCache: TranslationCache =
        RoomTranslationCache(database.translationCacheDao())

    val offlineTranslator: OfflineTranslator = OfflineDictionary(appContext)

    val scanSessionHolder: ScanSessionHolder = ScanSessionHolder()

    val onboardingStore: OnboardingStore = SharedPreferencesOnboardingStore(appContext)

    val languageDetector: LanguageDetector = MlKitLanguageDetector()

    val ocrEngine: OcrEngine = MlKitOcrEngine(appContext, languageDetector)

    private val httpClient = HttpClientFactory.create()

    private val translationProviders: List<TranslationProvider> = listOf(
        MyMemoryTranslationProvider(httpClient)
    )

    val translationRepository: TranslationRepository =
        TranslationRepositoryImpl(
            providers = translationProviders,
            cache = translationCache,
            offlineTranslator = offlineTranslator
        )

    val ttsController: TtsController = TtsController(appContext)
}
