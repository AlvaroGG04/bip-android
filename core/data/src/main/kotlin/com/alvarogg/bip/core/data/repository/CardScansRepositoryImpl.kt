package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.toCardScan
import com.alvarogg.bip.core.data.mapper.toEntity
import com.alvarogg.bip.core.data.scan.UidHasher
import com.alvarogg.bip.core.database.scan.CardScanDao
import com.alvarogg.bip.core.domain.repository.CardScansRepository
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject

/** Scan history in Room. Only the hash of the UID gets this far down. */
internal class CardScansRepositoryImpl @Inject constructor(
    private val dao: CardScanDao,
    private val uidHasher: UidHasher,
    private val clock: Clock,
) : CardScansRepository {

    override fun observeScans(): Flow<List<CardScan>> =
        dao.observeLatest(HISTORY_LIMIT).map { scans -> scans.map { it.toCardScan() } }

    override suspend fun save(reading: CardReading) {
        val scannedAt = clock.millis()
        // The first hash reads (or creates) the salt on disk.
        val uidHash = withContext(Dispatchers.IO) { uidHasher.hash(reading.uid) }
        dao.insert(reading.toEntity(scannedAt, uidHash))
    }

    override suspend fun clear() = dao.deleteAll()

    private companion object {
        const val HISTORY_LIMIT = 100
    }
}
