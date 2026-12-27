package com.alvarogg.bip.feature.nfc

import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.testing.MainDispatcherRule
import com.alvarogg.bip.feature.nfc.reader.CardReaderEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class NfcViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val reader = FakeCardReader()
    private val repository = FakeCardScansRepository()
    private val viewModel by lazy { NfcViewModel(repository) }

    private val card = CardReading(listOf("IsoDep", "NfcA"), uid = "04:11:22:33", historicalBytes = "AA:BB")

    @Test
    fun `the reader is on only while the tab is visible`() = runTest {
        viewModel
        runCurrent()
        assertFalse(reader.isOn)

        show(reader)
        assertTrue(reader.isOn)
        assertEquals(NfcContent.Ready, content())

        viewModel.onHidden()
        runCurrent()
        assertFalse(reader.isOn)
    }

    @Test
    fun `without nfc, or with it turned off, it says so`() = runTest {
        show(FakeCardReader(CardReaderEvent.Unavailable))
        assertEquals(NfcContent.Unavailable, content())

        show(FakeCardReader(CardReaderEvent.Disabled))
        assertEquals(NfcContent.Disabled, content())
    }

    @Test
    fun `turning nfc on with the screen in front starts waiting for a card`() = runTest {
        val disabled = FakeCardReader(CardReaderEvent.Disabled)
        show(disabled)

        disabled.send(CardReaderEvent.Ready)
        runCurrent()

        assertEquals(NfcContent.Ready, content())
    }

    @Test
    fun `a card is shown and added to the history`() = runTest {
        show(reader)

        reader.send(CardReaderEvent.CardRead(card))
        runCurrent()

        assertEquals(NfcContent.Read(card), content())
        assertEquals(listOf(listOf("IsoDep", "NfcA")), viewModel.uiState.value.history.map { it.technologies })
    }

    @Test
    fun `a card taken away too soon is not saved, and trying again works`() = runTest {
        show(reader)

        reader.send(CardReaderEvent.CardLost)
        runCurrent()
        assertEquals(NfcContent.CardLost, content())
        assertTrue(repository.scans.value.isEmpty())

        reader.send(CardReaderEvent.CardRead(card))
        runCurrent()
        assertEquals(NfcContent.Read(card), content())
    }

    @Test
    fun `coming back to the tab keeps the last card on screen`() = runTest {
        show(reader)
        reader.send(CardReaderEvent.CardRead(card))
        runCurrent()

        viewModel.onHidden()
        show(reader)

        assertEquals(NfcContent.Read(card), content())
        assertEquals(1, repository.scans.value.size)
    }

    @Test
    fun `clearing empties the history`() = runTest {
        show(reader)
        reader.send(CardReaderEvent.CardRead(card))
        runCurrent()

        viewModel.onClearHistory()
        runCurrent()

        assertTrue(viewModel.uiState.value.history.isEmpty())
    }

    private fun TestScope.show(reader: FakeCardReader) {
        viewModel.onVisible(reader)
        runCurrent()
    }

    private fun content() = viewModel.uiState.value.content
}
