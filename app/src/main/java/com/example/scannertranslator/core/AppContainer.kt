package com.example.scannertranslator.core

import android.content.Context
import com.example.scannertranslator.data.local.ScanStorage

class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext

    val scanStorage: ScanStorage = ScanStorage(appContext)
}
