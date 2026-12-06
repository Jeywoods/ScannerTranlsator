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
import com.example.scannertranslator.domain.model.NewHistoryItem
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.domain.model.TextBlock
import com.example.scannertranslator.domain.model.TranslationOrigin
import com.example.scannertranslator.domain.repository.HistoryRepository
import com.example.scannertranslator.domain.repository.TranslationRepository
import com.example.scannertranslator.tts.SpeechSynthesizer
import android.util.Log
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "ResultViewModel"

sealed interface BlockTranslationState {
    data object Loading : BlockTranslationState
    data class Success(
        val text: String,
        val origin: TranslationOrigin
    ) : BlockTranslationState
    data class Error(val message: String) : BlockTranslationState
}

data class ResultUiState(
    val scan: ScanResult? = null,
    val editableText: String = "",
    val sourceLanguage: Language = Languages.AUTO,
    val targetLanguage: Language = Languages.RUSSIAN,
    val detectedLanguage: Language? = null,
    val translation: String? = null,
    val translationOrigin: TranslationOrigin? = null,
    val isTranslating: Boolean = false,
    val translationError: String? = null,
    val blockTranslations: Map<Int, BlockTranslationState> = emptyMap(),
    val ttsMessage: String? = null
)

class ResultViewModel(
    scanSessionHolder: ScanSessionHolder,
    private val translationRepository: TranslationRepository,
    private val historyRepository: HistoryRepository,
    private val ttsController: SpeechSynthesizer
) : ViewModel() {

    private var translationJob: Job? = null
    private var historyId: Long? = null
    private val blockJobs = mutableMapOf<Int, Job>()
    private val blockCache = mutableMapOf<String, CachedBlock>()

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
            translationOrigin = null,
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
                translationOrigin = null,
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
                translationOrigin = null,
                translationError = AppError.SameLanguage.userMessage,
                isTranslating = false
            )
            return
        }

        translationJob?.cancel()
        _uiState.value = state.copy(
            translation = null,
            translationOrigin = null,
            isTranslating = true,
            translationError = null
        )

        translationJob = viewModelScope.launch {
            when (val result = translationRepository.translate(text, source, target)) {
                is AppResult.Success -> {
                    _uiState.value = _uiState.value.copy(
                        isTranslating = false,
                        translation = result.value.text,
                        translationOrigin = result.value.origin,
                        translationError = null
                    )
                    saveHistory(
                        translatedText = result.value.text,
                        source = source,
                        target = target
                    )
                }

                is AppResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isTranslating = false,
                        translation = null,
                        translationOrigin = null,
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
            setBlockState(
                block.id,
                BlockTranslationState.Success(cached.text, cached.origin)
            )
            return
        }

        blockJobs[block.id]?.cancel()
        setBlockState(block.id, BlockTranslationState.Loading)

        blockJobs[block.id] = viewModelScope.launch {
            when (val result = translationRepository.translate(block.text, source, target)) {
                is AppResult.Success -> {
                    blockCache[cacheKey] = CachedBlock(
                        text = result.value.text,
                        origin = result.value.origin
                    )
                    setBlockState(
                        block.id,
                        BlockTranslationState.Success(
                            text = result.value.text,
                            origin = result.value.origin
                        )
                    )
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

    private suspend fun saveHistory(
        translatedText: String,
        source: Language,
        target: Language
    ) {
        val state = _uiState.value
        val scan = state.scan ?: return

        try {
            val existingId = historyId ?: historyRepository.findIdByImagePath(scan.imagePath)
            if (existingId == null) {
                historyId = historyRepository.add(
                    NewHistoryItem(
                        sourceText = state.editableText.trim(),
                        translatedText = translatedText,
                        sourceLanguage = source,
                        targetLanguage = target,
                        imagePath = scan.imagePath
                    )
                )
            } else {
                historyId = existingId
                historyRepository.updateTranslation(
                    id = existingId,
                    sourceText = state.editableText.trim(),
                    translatedText = translatedText,
                    sourceLanguage = source,
                    targetLanguage = target
                )
            }
        } catch (error: Throwable) {
            Log.e(TAG, "Не удалось сохранить перевод в историю", error)
        }
    }

    override fun onCleared() {
        translationJob?.cancel()
        cancelBlockJobs()
        ttsController.stop()
        super.onCleared()
    }

    private data class CachedBlock(
        val text: String,
        val origin: TranslationOrigin
    )

    companion object {
        fun factory(
            scanSessionHolder: ScanSessionHolder,
            translationRepository: TranslationRepository,
            historyRepository: HistoryRepository,
            ttsController: SpeechSynthesizer
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ResultViewModel(
                    scanSessionHolder,
                    translationRepository,
                    historyRepository,
                    ttsController
                )
            }
        }
    }
}
