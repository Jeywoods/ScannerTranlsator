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
import com.example.scannertranslator.domain.model.TextBlock
import com.example.scannertranslator.domain.repository.TranslationRepository
import com.example.scannertranslator.tts.TtsController
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BlockTranslationState {
    data object Loading : BlockTranslationState
    data class Success(val text: String) : BlockTranslationState
    data class Error(val message: String) : BlockTranslationState
}

data class ResultUiState(
    val scan: ScanResult? = null,
    val editableText: String = "",
    val sourceLanguage: Language = Languages.AUTO,
    val targetLanguage: Language = Languages.RUSSIAN,
    val detectedLanguage: Language? = null,
    val translation: String? = null,
    val isTranslating: Boolean = false,
    val translationError: String? = null,
    val blockTranslations: Map<Int, BlockTranslationState> = emptyMap(),
    val ttsMessage: String? = null
)

class ResultViewModel(
    scanSessionHolder: ScanSessionHolder,
    private val translationRepository: TranslationRepository,
    private val ttsController: TtsController
) : ViewModel() {

    private var translationJob: Job? = null
    private val blockJobs = mutableMapOf<Int, Job>()
    private val blockCache = mutableMapOf<String, String>()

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
        cancelBlockJobs()
        _uiState.value = _uiState.value.copy(
            editableText = text,
            translation = null,
            translationError = null,
            isTranslating = false,
            blockTranslations = emptyMap()
        )
    }

    fun onSourceLanguageSelected(language: Language) {
        cancelBlockJobs()
        _uiState.value = _uiState.value.copy(
            sourceLanguage = language,
            blockTranslations = emptyMap()
        )
        translate()
    }

    fun onTargetLanguageSelected(language: Language) {
        cancelBlockJobs()
        _uiState.value = _uiState.value.copy(
            targetLanguage = language,
            blockTranslations = emptyMap()
        )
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

        val source = resolveSource(state)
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

    fun translateBlock(block: TextBlock) {
        val state = _uiState.value
        val source = resolveSource(state)
        val target = state.targetLanguage

        if (source.code == target.code) {
            setBlockState(block.id, BlockTranslationState.Error(AppError.SameLanguage.userMessage))
            return
        }

        val cacheKey = "${source.code}|${target.code}|${block.text}"
        blockCache[cacheKey]?.let { cached ->
            setBlockState(block.id, BlockTranslationState.Success(cached))
            return
        }

        blockJobs[block.id]?.cancel()
        setBlockState(block.id, BlockTranslationState.Loading)

        blockJobs[block.id] = viewModelScope.launch {
            when (val result = translationRepository.translate(block.text, source, target)) {
                is AppResult.Success -> {
                    blockCache[cacheKey] = result.value.text
                    setBlockState(block.id, BlockTranslationState.Success(result.value.text))
                }

                is AppResult.Failure -> {
                    setBlockState(block.id, BlockTranslationState.Error(result.error.userMessage))
                }
            }
        }
    }

    fun speak(text: String) {
        ttsController.speak(text, _uiState.value.targetLanguage.code) { message ->
            _uiState.value = _uiState.value.copy(ttsMessage = message)
        }
    }

    fun consumeTtsMessage() {
        _uiState.value = _uiState.value.copy(ttsMessage = null)
    }

    private fun setBlockState(blockId: Int, blockState: BlockTranslationState) {
        _uiState.value = _uiState.value.copy(
            blockTranslations = _uiState.value.blockTranslations + (blockId to blockState)
        )
    }

    private fun cancelBlockJobs() {
        blockJobs.values.forEach { it.cancel() }
        blockJobs.clear()
    }

    private fun resolveSource(state: ResultUiState): Language =
        if (state.sourceLanguage.isAuto) {
            state.detectedLanguage ?: Languages.ENGLISH
        } else {
            state.sourceLanguage
        }

    override fun onCleared() {
        translationJob?.cancel()
        cancelBlockJobs()
        ttsController.stop()
        super.onCleared()
    }

    companion object {
        fun factory(
            scanSessionHolder: ScanSessionHolder,
            translationRepository: TranslationRepository,
            ttsController: TtsController
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ResultViewModel(scanSessionHolder, translationRepository, ttsController)
            }
        }
    }
}
