package com.alvarogg.bip.feature.nfc

import com.alvarogg.bip.core.domain.repository.CardScansRepository
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan
import com.alvarogg.bip.feature.nfc.reader.CardReader
import com.alvarogg.bip.feature.nfc.reader.CardReaderEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update

/** A reader without hardware: the test decides which cards are held to it. */
class FakeCardReader(private val initial: CardReaderEvent = CardReaderEvent.Ready) : CardReader {

    private val cards = MutableSharedFlow<CardReaderEvent>(extraBufferCapacity = 8)

    /** Same rule as the real one: on while it is collected. */
    val isOn: Boolean get() = cards.subscriptionCount.value > 0

    override fun events(): Flow<CardReaderEvent> = cards.onStart { emit(initial) }

    fun send(event: CardReaderEvent) = check(cards.tryEmit(event))
}

class FakeCardScansRepository : CardScansRepository {

    val scans = MutableStateFlow(emptyList<CardScan>())

    override fun observeScans(): Flow<List<CardScan>> = scans

    override suspend fun save(reading: CardReading) = scans.update { current ->
        val id = current.size + 1L
        listOf(CardScan(id, scannedAtMillis = id, reading.technologies, uidHash = "hash$id")) + current
    }

    override suspend fun clear() {
        scans.value = emptyList()
    }
}
