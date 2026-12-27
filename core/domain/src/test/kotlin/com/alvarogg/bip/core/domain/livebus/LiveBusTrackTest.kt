package com.alvarogg.bip.core.domain.livebus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveBusTrackTest {

    @Test
    fun `a bus getting closer moves forward`() {
        val track = follow(500 to 120, 450 to 110)

        assertEquals(LiveBusStatus.APPROACHING, track.status)
        assertEquals(450, track.markerMeters)
        assertEquals(0, track.relocations)
    }

    @Test
    fun `a small rise leaves the bus still but reports EMT's meters`() {
        val track = follow(154 to 71, 186 to 86)

        assertEquals(154, track.markerMeters)
        assertEquals(BusReading(186, 86), track.reading)
        assertEquals(0, track.relocations)
    }

    @Test
    fun `after a small rise the bus waits until the meters go below it`() {
        assertEquals(154, follow(154 to 71, 186 to 86, 175 to 81).markerMeters)
        assertEquals(140, follow(154 to 71, 186 to 86, 175 to 81, 140 to 66).markerMeters)
    }

    @Test
    fun `a big rise puts the bus somewhere else`() {
        val track = follow(300 to 90, 401 to 130)

        assertEquals(401, track.markerMeters)
        assertEquals(1, track.relocations)
    }

    @Test
    fun `a rise of exactly the limit is still held`() {
        assertEquals(300, follow(300 to 90, 400 to 130).markerMeters)
    }

    @Test
    fun `several small rises that add up to a big one also relocate it`() {
        val track = follow(300 to 90, 360 to 110, 420 to 130)

        assertEquals(420, track.markerMeters)
        assertEquals(1, track.relocations)
    }

    @Test
    fun `real day bus - line 27 to stop 5333 - never goes backwards and arrives`() {
        // Seconds and meters recorded every 10 s on 2026-12-27.
        val recorded = listOf(
            175 to 729, 165 to 687, 155 to 645, 175 to 710, 165 to 669, 133 to 585, 123 to 541, 98 to 412,
            88 to 370, 69 to 279, 59 to 239, 49 to 198, 39 to 158, 11 to 45, 1 to 5,
        )
        val tracks = recorded.runningFold(LiveBusTrack()) { track, (seconds, meters) ->
            track.next(BusReading(meters, seconds))
        }.drop(1)

        val drawn = tracks.map { checkNotNull(it.markerMeters) }
        assertTrue("goes backwards: $drawn", drawn.zipWithNext().all { (before, after) -> after <= before })
        assertEquals(0, tracks.last().relocations)
        assertEquals(LiveBusStatus.ARRIVED, tracks.last().status)
    }

    @Test
    fun `arriving is final`() {
        val arrived = follow(60 to 20, 0 to 0)

        assertEquals(LiveBusStatus.ARRIVED, arrived.status)
        assertEquals(0, arrived.markerMeters)
        assertEquals(arrived, arrived.next(BusReading(9000, 1800)))
        assertEquals(arrived, arrived.next(null))
    }

    @Test
    fun `zero meters with minutes left is a bus waiting to start, not an arrival`() {
        val track = follow(0 to 170)

        assertEquals(LiveBusStatus.WAITING_TO_START, track.status)
        assertNull(track.markerMeters)
    }

    @Test
    fun `a few meters with many minutes left is also waiting`() {
        // Line 14 at stop 5333: 394 m and 33 minutes, still at the end of the line.
        assertEquals(LiveBusStatus.WAITING_TO_START, follow(394 to 1990).status)
    }

    @Test
    fun `a waiting bus whose countdown ends has not arrived`() {
        assertEquals(LiveBusStatus.WAITING_TO_START, follow(0 to 170, 0 to 20).status)
        assertEquals(LiveBusStatus.WAITING_TO_START, follow(0 to 170, null, 0 to 20).status)
    }

    @Test
    fun `a waiting bus is drawn when it sets off, and can arrive later`() {
        val moving = follow(0 to 170, 600 to 150)

        assertEquals(LiveBusStatus.APPROACHING, moving.status)
        assertEquals(600, moving.markerMeters)
        assertEquals(0, moving.relocations)
        assertEquals(LiveBusStatus.ARRIVED, moving.next(BusReading(0, 0)).status)
    }

    @Test
    fun `at the first stop of the line a bus never arrives`() {
        val atStart = LiveBusTrack().next(BusReading(0, 10), lineStartsAtStop = true)
        val reaching = LiveBusTrack().next(BusReading(60, 20), lineStartsAtStop = true)

        assertEquals(LiveBusStatus.WAITING_TO_START, atStart.status)
        assertEquals(LiveBusStatus.MISSING, reaching.next(null, lineStartsAtStop = true).status)
    }

    @Test
    fun `slow traffic is not waiting to start`() {
        assertEquals(LiveBusStatus.APPROACHING, follow(95 to 69).status)
        assertEquals(LiveBusStatus.APPROACHING, follow(32 to 51).status)
    }

    @Test
    fun `a bus dropped by EMT just before the stop has arrived`() {
        val track = follow(97 to 23, 55 to 13, null)

        assertEquals(LiveBusStatus.ARRIVED, track.status)
        assertEquals(0, track.markerMeters)
    }

    @Test
    fun `a bus dropped further away is missing and stays where it was`() {
        val track = follow(274 to 65, 228 to 54, null)

        assertEquals(LiveBusStatus.MISSING, track.status)
        assertEquals(228, track.markerMeters)
    }

    @Test
    fun `a missing bus can come back`() {
        val track = follow(228 to 54, null, 150 to 40)

        assertEquals(LiveBusStatus.APPROACHING, track.status)
        assertEquals(150, track.markerMeters)
    }

    @Test
    fun `a bus that was never there is missing`() {
        assertEquals(LiveBusTrack(status = LiveBusStatus.MISSING), follow(null))
    }

    @Test
    fun `without a time, the bus is placed but never arrives`() {
        assertEquals(LiveBusStatus.APPROACHING, follow(500 to null).status)
        assertEquals(LiveBusStatus.WAITING_TO_START, follow(0 to null).status)
    }

    /** Meters and seconds of each answer; null when the bus is not in it. */
    private fun follow(vararg answers: Pair<Int, Int?>?): LiveBusTrack =
        answers.fold(LiveBusTrack()) { track, answer ->
            track.next(answer?.let { (meters, seconds) -> BusReading(meters, seconds) })
        }
}
