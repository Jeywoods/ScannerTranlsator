package com.example.scannertranslator

import android.app.Application
import com.example.scannertranslator.core.AppContainer

class ScannerApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
