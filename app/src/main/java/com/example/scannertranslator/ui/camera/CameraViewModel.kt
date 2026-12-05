package com.example.scannertranslator.ui.camera

import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.toUprightBitmap
import com.example.scannertranslator.data.local.ScanStorage
import com.example.scannertranslator.domain.model.ScanResult
import com.example.scannertranslator.domain.repository.OcrEngine
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CameraUiState(
    val isProcessing: Boolean = false,
    val scan: ScanResult? = null,
    val errorMessage: String? = null
)

class CameraViewModel(
    private val scanStorage: ScanStorage,
    private val ocrEngine: OcrEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun onShutterPressed() {
        _uiState.value = CameraUiState(isProcessing = true)
    }

    fun onCaptureUnavailable(message: String) {
        _uiState.value = CameraUiState(errorMessage = message)
    }

    fun onImageCaptured(image: ImageProxy) {
        viewModelScope.launch {
            val bitmap = try {
                withContext(Dispatchers.Default) { image.toUprightBitmap() }
            } catch (error: Throwable) {
                image.close()
                _uiState.value = CameraUiState(
                    errorMessage = error.message ?: "Не удалось обработать снимок"
                )
                return@launch
            }
            image.close()

            val file = try {
                scanStorage.saveScan(bitmap)
            } catch (error: Throwable) {
                _uiState.value = CameraUiState(
                    errorMessage = error.message ?: "Не удалось сохранить снимок"
                )
                return@launch
            } finally {
                bitmap.recycle()
            }

            recognize(file)
        }
    }

    fun onGalleryImagePicked(uri: Uri) {
        _uiState.value = CameraUiState(isProcessing = true)
        viewModelScope.launch {
            val file = try {
                scanStorage.importImage(uri)
            } catch (error: Throwable) {
                _uiState.value = CameraUiState(
                    errorMessage = error.message ?: "Не удалось открыть изображение"
                )
                return@launch
            }
            recognize(file)
        }
    }

    fun onCameraError(error: Throwable) {
        _uiState.value = CameraUiState(
            errorMessage = error.message ?: "Камера недоступна"
        )
    }

    fun consumeScan() {
        _uiState.value = _uiState.value.copy(scan = null)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private suspend fun recognize(file: File) {
        when (val result = ocrEngine.recognize(file.absolutePath)) {
            is AppResult.Success -> {
                _uiState.value = CameraUiState(scan = result.value)
            }

            is AppResult.Failure -> {
                _uiState.value = CameraUiState(errorMessage = result.error.userMessage)
            }
        }
    }

    companion object {
        fun factory(
            scanStorage: ScanStorage,
            ocrEngine: OcrEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CameraViewModel(scanStorage, ocrEngine) }
        }
    }
}
