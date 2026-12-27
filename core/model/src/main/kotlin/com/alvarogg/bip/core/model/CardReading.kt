package com.alvarogg.bip.core.model

/**
 * What an NFC card says about itself before any of its content is read. Only for the screen:
 * the full [uid] is never stored (see [CardScan]).
 *
 * @property technologies Android's names for what the card supports, e.g. "IsoDep" or "NfcA".
 * @property uid Identifier in hex, e.g. "04:A2:3B:1C".
 * @property historicalBytes For IsoDep cards, the historical bytes of the ATS (or the higher layer
 * response of type B cards) in hex; null when there are none.
 */
data class CardReading(
    val technologies: List<String>,
    val uid: String,
    val historicalBytes: String?,
) {
    /**
     * ISO 14443-3 reserves 4-byte UIDs starting with 08 for random ones: the card (often a phone, an
     * ID or a bank card) makes up a new one each time, so it cannot be recognised later.
     */
    val hasRandomUid: Boolean get() = uid.length == RANDOM_UID_LENGTH && uid.startsWith("08")

    private companion object {
        /** Four bytes as "08:12:34:56". */
        const val RANDOM_UID_LENGTH = 11
    }
}

/**
 * A past scan, as kept in the history.
 *
 * @property uidHash Salted hash of the UID: tells whether two scans are the same card, not which one.
 */
data class CardScan(
    val id: Long,
    val scannedAtMillis: Long,
    val technologies: List<String>,
    val uidHash: String,
)
