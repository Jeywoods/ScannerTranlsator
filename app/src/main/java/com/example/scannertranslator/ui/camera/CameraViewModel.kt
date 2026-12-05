package com.example.scannertranslator.ui.camera

import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.core.toUprightBitmap
import com.example.scannertranslator.data.local.ScanStorage
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CameraUiState(
    val isCapturing: Boolean = false,
    val savedScan: File? = null,
    val errorMessage: String? = null
)

class CameraViewModel(private val scanStorage: ScanStorage) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun onShutterPressed() {
        _uiState.value = _uiState.value.copy(
            isCapturing = true,
            savedScan = null,
            errorMessage = null
        )
    }

    fun onCaptureUnavailable(message: String) {
        _uiState.value = _uiState.value.copy(isCapturing = false, errorMessage = message)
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

            try {
                val file = scanStorage.saveScan(bitmap)
                _uiState.value = CameraUiState(savedScan = file)
            } catch (error: Throwable) {
                _uiState.value = CameraUiState(
                    errorMessage = error.message ?: "Не удалось сохранить снимок"
                )
            } finally {
                bitmap.recycle()
            }
        }
    }

    fun onGalleryImagePicked(uri: Uri) {
        _uiState.value = CameraUiState(isCapturing = true)
        viewModelScope.launch {
            try {
                val file = scanStorage.importImage(uri)
                _uiState.value = CameraUiState(savedScan = file)
            } catch (error: Throwable) {
                _uiState.value = CameraUiState(
                    errorMessage = error.message ?: "Не удалось открыть изображение"
                )
            }
        }
    }

    fun onCameraError(error: Throwable) {
        _uiState.value = CameraUiState(
            errorMessage = error.message ?: "Камера недоступна"
        )
    }

    fun dismissSavedScan() {
        _uiState.value = _uiState.value.copy(savedScan = null)
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    companion object {
        fun factory(scanStorage: ScanStorage): ViewModelProvider.Factory = viewModelFactory {
            initializer { CameraViewModel(scanStorage) }
        }
    }
}
