package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan
import kotlinx.coroutines.flow.Flow

/** History of the NFC cards read on this device. */
interface CardScansRepository {

    /** The latest scans, newest first; emits again on every change. */
    fun observeScans(): Flow<List<CardScan>>

    /** Adds [reading] to the history. Its UID is hashed first: the UID itself is never stored. */
    suspend fun save(reading: CardReading)

    suspend fun clear()
}
