package com.example.scannertranslator.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.scannertranslator.domain.model.HistoryItem
import com.example.scannertranslator.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HistoryFilter { ALL, FAVORITES }

data class HistoryUiState(
    val items: List<HistoryItem> = emptyList(),
    val filter: HistoryFilter = HistoryFilter.ALL,
    val isLoading: Boolean = true
)

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {

    private val filter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> =
        combine(filter, repository.observeHistory()) { currentFilter, items ->
            val visible = if (currentFilter == HistoryFilter.FAVORITES) {
                items.filter { it.favorite }
            } else {
                items
            }
            HistoryUiState(
                items = visible,
                filter = currentFilter,
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HistoryUiState()
        )

    fun setFilter(value: HistoryFilter) {
        filter.value = value
    }

    fun toggleFavorite(item: HistoryItem) {
        viewModelScope.launch {
            repository.setFavorite(item.id, !item.favorite)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            repository.delete(id)
        }
    }

    companion object {
        fun factory(repository: HistoryRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { HistoryViewModel(repository) }
            }
    }
}
