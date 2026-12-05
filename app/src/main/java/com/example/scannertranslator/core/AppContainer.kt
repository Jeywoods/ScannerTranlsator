package com.example.scannertranslator.core

import android.content.Context

/**
 * Ручной DI-контейнер: единственное место, где создаются долгоживущие зависимости.
 * Наполняется по мере развития проекта (Room, сеть, OCR, перевод).
 */
class AppContainer(context: Context) {

    val appContext: Context = context.applicationContext
}
