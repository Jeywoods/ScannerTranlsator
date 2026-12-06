package com.example.scannertranslator.ui.history

import com.example.scannertranslator.testutil.FakeHistoryRepository
import com.example.scannertranslator.testutil.sampleHistoryItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryDetailViewModelTest {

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
    fun `загружает запись по id`() = runTest(dispatcher) {
        val repository = FakeHistoryRepository()
        repository.items.value = listOf(sampleHistoryItem(id = 7))

        val viewModel = HistoryDetailViewModel(repository, 7)
        advanceUntilIdle()

        assertEquals(7L, viewModel.uiState.value.item?.id)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `переключает избранное`() = runTest(dispatcher) {
        val repository = FakeHistoryRepository()
        val item = sampleHistoryItem(id = 7, favorite = false)
        repository.items.value = listOf(item)

        val viewModel = HistoryDetailViewModel(repository, 7)
        advanceUntilIdle()

        viewModel.toggleFavorite()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.item!!.favorite)
        assertEquals(7L to true, repository.lastFavorite)
    }

    @Test
    fun `отсутствующая запись даёт пустое состояние`() = runTest(dispatcher) {
        val viewModel = HistoryDetailViewModel(FakeHistoryRepository(), 99)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.item)
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
