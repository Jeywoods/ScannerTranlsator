package com.example.scannertranslator.ui.result

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.core.ScanSessionHolder
import com.example.scannertranslator.domain.model.ScanResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ResultUiState(
    val scan: ScanResult? = null,
    val editableText: String = ""
)

class ResultViewModel(scanSessionHolder: ScanSessionHolder) : ViewModel() {

    private val _uiState = MutableStateFlow(
        scanSessionHolder.scan.value?.let { scan ->
            ResultUiState(scan = scan, editableText = scan.recognizedText)
        } ?: ResultUiState()
    )
    val uiState: StateFlow<ResultUiState> = _uiState.asStateFlow()

    fun onTextChanged(text: String) {
        _uiState.value = _uiState.value.copy(editableText = text)
    }

    companion object {
        fun factory(scanSessionHolder: ScanSessionHolder): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ResultViewModel(scanSessionHolder) }
            }
    }
}
