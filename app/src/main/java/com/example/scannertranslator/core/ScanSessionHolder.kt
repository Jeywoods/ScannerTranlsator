package com.example.scannertranslator.core

import com.example.scannertranslator.domain.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Хранит последний распознанный скан, пока пользователь работает с экраном
 * результата. Живёт в AppContainer, поэтому переживает смену экранов.
 */
class ScanSessionHolder {

    private val _scan = MutableStateFlow<ScanResult?>(null)
    val scan: StateFlow<ScanResult?> = _scan.asStateFlow()

    fun set(scan: ScanResult) {
        _scan.value = scan
    }

    fun clear() {
        _scan.value = null
    }
}
