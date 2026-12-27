package com.alvarogg.bip.feature.nfc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alvarogg.bip.core.domain.repository.CardScansRepository
import com.alvarogg.bip.feature.nfc.reader.CardReader
import com.alvarogg.bip.feature.nfc.reader.CardReaderEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Shows the card held to the phone and keeps the history of scans. */
@HiltViewModel
class NfcViewModel @Inject constructor(
    private val repository: CardScansRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NfcUiState())
    val uiState: StateFlow<NfcUiState> = _uiState.asStateFlow()

    private var readerJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeScans().collect { scans -> _uiState.update { it.copy(history = scans) } }
        }
    }

    /** The screen is in front: turns [reader] on. It is tied to the activity, so it is only held until [onHidden]. */
    fun onVisible(reader: CardReader) {
        readerJob?.cancel()
        readerJob = viewModelScope.launch {
            reader.events().collect(::onReaderEvent)
        }
    }

    /** Another screen, another app or the screen off: turns the reader off. */
    fun onHidden() {
        readerJob?.cancel()
        readerJob = null
    }

    fun onClearHistory() {
        viewModelScope.launch { repository.clear() }
    }

    private fun onReaderEvent(event: CardReaderEvent) = when (event) {
        CardReaderEvent.Unavailable -> show(NfcContent.Unavailable)
        CardReaderEvent.Disabled -> show(NfcContent.Disabled)
        CardReaderEvent.CardLost -> show(NfcContent.CardLost)
        // Coming back to the screen turns the reader on again: keep the last card on screen.
        CardReaderEvent.Ready -> if (_uiState.value.content is NfcContent.Read) Unit else show(NfcContent.Ready)
        is CardReaderEvent.CardRead -> {
            show(NfcContent.Read(event.reading))
            // Not a child of the reader's job: leaving the screen right after a scan still saves it.
            viewModelScope.launch { repository.save(event.reading) }
            Unit
        }
    }

    private fun show(content: NfcContent) = _uiState.update { it.copy(content = content) }
}
