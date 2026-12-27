package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.database.scan.CardScanEntity
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan

private const val SEPARATOR = ","

internal fun CardScanEntity.toCardScan() = CardScan(
    id = id,
    scannedAtMillis = scannedAt,
    technologies = technologies.split(SEPARATOR).filter { it.isNotEmpty() },
    uidHash = uidHash,
)

/** Takes the hash and leaves out the UID and the historical bytes. */
internal fun CardReading.toEntity(scannedAt: Long, uidHash: String) = CardScanEntity(
    scannedAt = scannedAt,
    technologies = technologies.joinToString(SEPARATOR),
    uidHash = uidHash,
)
