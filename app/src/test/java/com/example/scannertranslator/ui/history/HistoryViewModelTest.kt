package com.example.scannertranslator.ui.history

import com.example.scannertranslator.testutil.FakeHistoryRepository
import com.example.scannertranslator.testutil.sampleHistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `фильтр избранного показывает только избранные записи`() = runTest(dispatcher) {
        val repository = FakeHistoryRepository()
        repository.items.value = listOf(
            sampleHistoryItem(id = 1, favorite = false),
            sampleHistoryItem(id = 2, favorite = true)
        )
        val viewModel = HistoryViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.items.size)

        viewModel.setFilter(HistoryFilter.FAVORITES)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.items.size)
        assertEquals(2L, viewModel.uiState.value.items.first().id)
    }

    @Test
    fun `переключение избранного вызывает репозиторий`() = runTest(dispatcher) {
        val repository = FakeHistoryRepository()
        val item = sampleHistoryItem(id = 1, favorite = false)
        repository.items.value = listOf(item)
        val viewModel = HistoryViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.toggleFavorite(item)
        advanceUntilIdle()

        assertEquals(1L to true, repository.lastFavorite)
    }

    @Test
    fun `удаление вызывает репозиторий`() = runTest(dispatcher) {
        val repository = FakeHistoryRepository()
        repository.items.value = listOf(sampleHistoryItem(id = 1))
        val viewModel = HistoryViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        viewModel.delete(1)
        advanceUntilIdle()

        assertTrue(repository.deleted.contains(1L))
    }
}
