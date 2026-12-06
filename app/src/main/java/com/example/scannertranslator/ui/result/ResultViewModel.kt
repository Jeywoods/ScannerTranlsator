package com.example.scannertranslator.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.ScanSessionHolder
import com.example.scannertranslator.domain.model.Language
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.domain.repository.TranslationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ResultUiState(
    val scan: ScanResult? = null,
    val editableText: String = "",
    val sourceLanguage: Language = Languages.AUTO,
    val targetLanguage: Language = Languages.RUSSIAN,
    val detectedLanguage: Language? = null,
    val translation: String? = null,
    val isTranslating: Boolean = false,
    val translationError: String? = null
)

class ResultViewModel(
    scanSessionHolder: ScanSessionHolder,
    private val translationRepository: TranslationRepository
) : ViewModel() {

    private var translationJob: Job? = null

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

    init {
        translate()
    }

    fun onTextChanged(text: String) {
        translationJob?.cancel()
        _uiState.value = _uiState.value.copy(
            editableText = text,
            translation = null,
            translationError = null,
            isTranslating = false
        )
    }

    fun onSourceLanguageSelected(language: Language) {
        _uiState.value = _uiState.value.copy(sourceLanguage = language)
        translate()
    }

    fun onTargetLanguageSelected(language: Language) {
        _uiState.value = _uiState.value.copy(targetLanguage = language)
        translate()
    }

    fun translate() {
        val state = _uiState.value
        val text = state.editableText.trim()
        if (text.isEmpty()) {
            translationJob?.cancel()
            _uiState.value = state.copy(
                translation = null,
                translationError = null,
                isTranslating = false
            )
            return
        }

        val source = if (state.sourceLanguage.isAuto) {
            state.detectedLanguage ?: Languages.ENGLISH
        } else {
            state.sourceLanguage
        }
        val target = state.targetLanguage

        if (source.code == target.code) {
            translationJob?.cancel()
            _uiState.value = state.copy(
                translation = null,
                translationError = AppError.SameLanguage.userMessage,
                isTranslating = false
            )
            return
        }

        translationJob?.cancel()
        _uiState.value = state.copy(
            isTranslating = true,
            translationError = null
        )

        translationJob = viewModelScope.launch {
            when (val result = translationRepository.translate(text, source, target)) {
                is AppResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isTranslating = false,
                        translation = result.value.text,
                        translationError = null
                    )
                }

                is AppResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isTranslating = false,
                        translation = null,
                        translationError = result.error.userMessage
                    )
                }
            }
        }
    }

    override fun onCleared() {
        translationJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(
            scanSessionHolder: ScanSessionHolder,
            translationRepository: TranslationRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ResultViewModel(scanSessionHolder, translationRepository) }
        }
    }
}
