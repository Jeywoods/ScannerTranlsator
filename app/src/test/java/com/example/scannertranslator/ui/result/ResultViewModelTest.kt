package com.example.scannertranslator.ui.result

import com.example.scannertranslator.core.AppError
import com.example.scannertranslator.core.AppResult
import com.example.scannertranslator.core.ScanSessionHolder
import com.example.scannertranslator.domain.model.Languages
import com.example.scannertranslator.domain.model.TranslationOrigin
import com.example.scannertranslator.domain.model.TranslationResult
import com.example.scannertranslator.testutil.FakeHistoryRepository
import com.example.scannertranslator.testutil.FakeSpeechSynthesizer
import com.example.scannertranslator.testutil.FakeTranslationRepository
import com.example.scannertranslator.testutil.sampleScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ResultViewModelTest {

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
    fun `автоматически переводит текст и сохраняет историю`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository()
        val history = FakeHistoryRepository()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = history,
            ttsController = FakeSpeechSynthesizer()
        )

        advanceUntilIdle()

        assertEquals("перевод: Hello world", viewModel.uiState.value.translation)
        assertEquals(TranslationOrigin.NETWORK, viewModel.uiState.value.translationOrigin)
        assertEquals(1, repository.calls.size)
        assertEquals(1, history.added.size)
        assertEquals("Hello world", history.added.first().sourceText)
    }

    @Test
    fun `правка текста сбрасывает перевод и обновляет запись истории`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository()
        val history = FakeHistoryRepository()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = history,
            ttsController = FakeSpeechSynthesizer()
        )
        advanceUntilIdle()

        viewModel.onTextChanged("New text")
        assertNull(viewModel.uiState.value.translation)

        viewModel.translate()
        advanceUntilIdle()

        assertEquals("New text", repository.calls.last().first)
        assertEquals(1, history.added.size)
        assertEquals(1, history.updates.size)
        assertEquals("New text", history.updates.first().sourceText)
    }

    @Test
    fun `перевод блока не переводит остальные блоки и кешируется`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = FakeHistoryRepository(),
            ttsController = FakeSpeechSynthesizer()
        )
        advanceUntilIdle()

        val block = viewModel.uiState.value.scan!!.blocks.first()
        val callsBefore = repository.calls.size

        viewModel.translateBlock(block)
        advanceUntilIdle()

        val blockState = viewModel.uiState.value.blockTranslations[block.id]
        assertTrue(blockState is BlockTranslationState.Success)
        assertEquals(block.text, repository.calls.last().first)

        viewModel.translateBlock(block)
        advanceUntilIdle()

        assertEquals(callsBefore + 1, repository.calls.size)
    }

    @Test
    fun `одинаковые языки дают понятную ошибку`() = runTest(dispatcher) {
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = FakeTranslationRepository(),
            historyRepository = FakeHistoryRepository(),
            ttsController = FakeSpeechSynthesizer()
        )
        advanceUntilIdle()

        viewModel.onTargetLanguageSelected(Languages.ENGLISH)
        advanceUntilIdle()

        assertEquals(
            AppError.SameLanguage.userMessage,
            viewModel.uiState.value.translationError
        )
    }

    @Test
    fun `ошибка сети показывается и не сохраняет историю`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository(
            handler = { _, _, _ -> AppResult.Failure(AppError.Network) }
        )
        val history = FakeHistoryRepository()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = history,
            ttsController = FakeSpeechSynthesizer()
        )

        advanceUntilIdle()

        assertEquals(AppError.Network.userMessage, viewModel.uiState.value.translationError)
        assertTrue(history.added.isEmpty())
    }

    @Test
    fun `перевод из офлайн-словаря помечается origin OFFLINE`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository(
            handler = { _, source, _ ->
                AppResult.Success(
                    TranslationResult(
                        text = "привет",
                        sourceLanguage = source,
                        origin = TranslationOrigin.OFFLINE
                    )
                )
            }
        )
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = FakeHistoryRepository(),
            ttsController = FakeSpeechSynthesizer()
        )

        advanceUntilIdle()

        assertEquals(TranslationOrigin.OFFLINE, viewModel.uiState.value.translationOrigin)
    }

    @Test
    fun `озвучка использует целевой язык и сообщает об ошибке`() = runTest(dispatcher) {
        val speech = FakeSpeechSynthesizer()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = FakeTranslationRepository(),
            historyRepository = FakeHistoryRepository(),
            ttsController = speech
        )
        advanceUntilIdle()

        viewModel.speak("Привет")

        assertEquals("Привет", speech.spokenText)
        assertEquals("ru", speech.spokenLanguage)

        speech.emitMessage("Голос не установлен")
        assertEquals("Голос не установлен", viewModel.uiState.value.ttsMessage)

        viewModel.consumeTtsMessage()
        assertNull(viewModel.uiState.value.ttsMessage)
    }

    @Test
    fun `правка во время автоперевода отменяет запрос`() = runTest(dispatcher) {
        val repository = FakeTranslationRepository()
        val viewModel = ResultViewModel(
            scanSessionHolder = holder(),
            translationRepository = repository,
            historyRepository = FakeHistoryRepository(),
            ttsController = FakeSpeechSynthesizer()
        )

        viewModel.onTextChanged("Updated")
        advanceUntilIdle()

        assertEquals(0, repository.calls.size)
        assertNull(viewModel.uiState.value.translation)
    }

    private fun holder(): ScanSessionHolder =
        ScanSessionHolder().apply { set(sampleScan()) }
}
