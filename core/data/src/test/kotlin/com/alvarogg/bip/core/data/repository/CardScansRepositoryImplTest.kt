package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.scan.InstallationSalt
import com.alvarogg.bip.core.data.scan.UidHasher
import com.alvarogg.bip.core.database.scan.CardScanDao
import com.alvarogg.bip.core.database.scan.CardScanEntity
import com.alvarogg.bip.core.model.CardReading
import com.alvarogg.bip.core.model.CardScan
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class CardScansRepositoryImplTest {

    private val now = Instant.parse("2026-12-27T10:00:00Z")
    private val saved = mutableListOf<CardScanEntity>()
    private val dao: CardScanDao = mockk {
        coEvery { insert(capture(saved)) } returns Unit
    }
    private val card = CardReading(listOf("IsoDep", "NfcA"), uid = "04:A2:3B:1C", historicalBytes = "C1:05")

    @Test
    fun `keeps the time and the technologies, but not the uid nor the historical bytes`() = runTest {
        repository(salt = 1).save(card)

        val scan = saved.single()
        assertEquals(now.toEpochMilli(), scan.scannedAt)
        assertEquals("IsoDep,NfcA", scan.technologies)
        listOf(card.uid, card.uid.replace(":", ""), "C1:05").forEach {
            assertFalse(scan.toString().contains(it, ignoreCase = true))
        }
        assertTrue(scan.uidHash.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun `the same card has the same hash, and another card a different one`() = runTest {
        val repository = repository(salt = 1)

        repository.save(card)
        repository.save(card)
        repository.save(card.copy(uid = "04:A2:3B:1D"))

        assertEquals(saved[0].uidHash, saved[1].uidHash)
        assertNotEquals(saved[0].uidHash, saved[2].uidHash)
    }

    @Test
    fun `another installation gives the same card another hash`() = runTest {
        repository(salt = 1).save(card)
        repository(salt = 2).save(card)

        assertNotEquals(saved[0].uidHash, saved[1].uidHash)
    }

    @Test
    fun `reads the history as domain models`() = runTest {
        every { dao.observeLatest(any()) } returns flowOf(listOf(CardScanEntity(7, 1_000, "IsoDep,NfcA", "abc")))

        assertEquals(
            listOf(CardScan(id = 7, scannedAtMillis = 1_000, technologies = listOf("IsoDep", "NfcA"), uidHash = "abc")),
            repository(salt = 1).observeScans().first(),
        )
    }

    private fun repository(salt: Byte) = CardScansRepositoryImpl(
        dao = dao,
        uidHasher = UidHasher(
            object : InstallationSalt {
                override fun get() = ByteArray(32) { salt }
            },
        ),
        clock = Clock.fixed(now, ZoneOffset.UTC),
    )
}
