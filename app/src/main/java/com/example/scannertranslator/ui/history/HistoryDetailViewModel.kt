package com.example.scannertranslator.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.domain.model.HistoryItem
import com.example.scannertranslator.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HistoryDetailUiState(
    val item: HistoryItem? = null,
    val isLoading: Boolean = true
)

class HistoryDetailViewModel(
    private val repository: HistoryRepository,
    private val historyId: Long
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryDetailUiState())
    val uiState: StateFlow<HistoryDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val item = repository.findById(historyId)
            _uiState.value = HistoryDetailUiState(item = item, isLoading = false)
        }
    }

    fun toggleFavorite() {
        val item = _uiState.value.item ?: return
        viewModelScope.launch {
            repository.setFavorite(item.id, !item.favorite)
            _uiState.value = _uiState.value.copy(
                item = item.copy(favorite = !item.favorite)
            )
        }
    }

    companion object {
        fun factory(
            repository: HistoryRepository,
            historyId: Long
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryDetailViewModel(repository, historyId) }
        }
    }
}
