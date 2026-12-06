package com.example.scannertranslator.tts

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale
import java.util.UUID

/**
 * Обёртка над системным TextToSpeech.
 * Инициализация асинхронная: первый вызов запоминает текст и озвучивает его,
 * когда движок будет готов.
 */
class TtsController(context: Context) : SpeechSynthesizer {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var engine: TextToSpeech? = null
    private var isReady = false
    private var pendingUtterance: PendingUtterance? = null
    private var messageSink: ((String) -> Unit)? = null

    override fun speak(text: String, languageTag: String, onMessage: (String) -> Unit) {
        if (text.isBlank()) return
        messageSink = onMessage

        if (isReady) {
            speakNow(text, languageTag)
            return
        }

        pendingUtterance = PendingUtterance(text, languageTag)
        if (engine == null) {
            initializeEngine()
        }
    }

    override fun stop() {
        pendingUtterance = null
        engine?.stop()
    }

    fun shutdown() {
        stop()
        engine?.shutdown()
        engine = null
        isReady = false
    }

    private fun initializeEngine() {
        engine = TextToSpeech(appContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    isReady = true
                    pendingUtterance?.let { speakNow(it.text, it.languageTag) }
                    pendingUtterance = null
                } else {
                    isReady = false
                    engine = null
                    pendingUtterance = null
                    messageSink?.invoke("Озвучка недоступна на этом устройстве")
                }
            }
        }
    }

    private fun speakNow(text: String, languageTag: String) {
        val tts = engine ?: return
        val locale = Locale.forLanguageTag(languageTag)
        val availability = tts.isLanguageAvailable(locale)

        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            messageSink?.invoke("Для языка «${locale.displayLanguage}» не установлен голос")
            return
        }

        tts.language = locale
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    private data class PendingUtterance(
        val text: String,
        val languageTag: String
    )
}
