package com.alvarogg.bip.feature.nfc

import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan

/** Everything the NFC screen shows. */
data class NfcUiState(
    val content: NfcContent = NfcContent.Starting,
    /** Past scans, newest first. */
    val history: List<CardScan> = emptyList(),
)

sealed interface NfcContent {

    /** The state of NFC is not known yet: lasts one frame, draws nothing. */
    data object Starting : NfcContent

    /** The device has no NFC. */
    data object Unavailable : NfcContent

    /** NFC is off; the screen opens its settings. */
    data object Disabled : NfcContent

    /** Waiting for a card. */
    data object Ready : NfcContent

    /** The last card read, in full: this is the only place its UID is shown. */
    data class Read(val reading: CardReading) : NfcContent

    /** The card was taken away too soon. */
    data object CardLost : NfcContent
}
