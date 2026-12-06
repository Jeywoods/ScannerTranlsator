package com.example.scannertranslator.domain.repository

interface OnboardingStore {
    fun isHintShown(hintId: String): Boolean
    fun markHintShown(hintId: String)
}
