package com.example.scannertranslator.tts

interface SpeechSynthesizer {
    fun speak(text: String, languageTag: String, onMessage: (String) -> Unit)
    fun stop()
}
