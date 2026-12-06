package com.example.scannertranslator.data.local

import android.content.Context
import com.example.scannertranslator.domain.repository.OnboardingStore

private const val PREFS_NAME = "onboarding"

class SharedPreferencesOnboardingStore(context: Context) : OnboardingStore {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun isHintShown(hintId: String): Boolean = prefs.getBoolean(hintId, false)

    override fun markHintShown(hintId: String) {
        prefs.edit().putBoolean(hintId, true).apply()
    }
}
