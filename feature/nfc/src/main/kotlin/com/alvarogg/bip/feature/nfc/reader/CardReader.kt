package com.alvarogg.bip.feature.nfc.reader

import com.alvarogg.bip.core.model.CardReading
import kotlinx.coroutines.flow.Flow

/** The NFC hardware as the ViewModel sees it, so tests can use a fake one. */
interface CardReader {

    /**
     * Collecting this turns the reader on and cancelling turns it off. It starts with the state of
     * NFC and never completes on its own.
     */
    fun events(): Flow<CardReaderEvent>
}

sealed interface CardReaderEvent {

    /** The device has no NFC. */
    data object Unavailable : CardReaderEvent

    /** NFC is turned off in the system settings. */
    data object Disabled : CardReaderEvent

    /** Waiting for a card. */
    data object Ready : CardReaderEvent

    data class CardRead(val reading: CardReading) : CardReaderEvent

    /** The card was taken away before it could be read. */
    data object CardLost : CardReaderEvent
}
