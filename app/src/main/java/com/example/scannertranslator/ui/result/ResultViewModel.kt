package com.example.scannertranslator.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.core.ScanSessionHolder
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ResultUiState(
    val scan: ScanResult? = null,
    val editableText: String = "",
    val sourceLanguage: Language = Languages.AUTO,
    val targetLanguage: Language = Languages.RUSSIAN,
    val detectedLanguage: Language? = null
)

class ResultViewModel(scanSessionHolder: ScanSessionHolder) : ViewModel() {

    private val _uiState = MutableStateFlow(
        scanSessionHolder.scan.value?.let { scan ->
            ResultUiState(
                scan = scan,
                editableText = scan.recognizedText,
                detectedLanguage = Languages.fromCode(scan.detectedLanguageTag)
            )
        } ?: ResultUiState()
    )
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    fun onTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(editableText = text)
    }

    fun onSourceLanguageSelected(language: Language) {
        _uiState.value = _uiState.value.copy(sourceLanguage = language)
    }

    fun onTargetLanguageSelected(language: Language) {
        _uiState.value = _uiState.value.copy(targetLanguage = language)
    }

    companion object {
        fun factory(scanSessionHolder: ScanSessionHolder): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ResultViewModel(scanSessionHolder) }
            }
    }
}
