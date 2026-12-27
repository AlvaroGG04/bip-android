package com.alvarogg.bip.core.domain.livebus

/** What EMT says about the followed bus in one answer. */
data class BusReading(
    val metersLeft: Int,
    /** Null when EMT gives no time. */
    val secondsLeft: Int?,
)

enum class LiveBusStatus {
    /** No answer about the bus yet. */
    SEARCHING,

    APPROACHING,

    /** At the end of its line, before starting the trip. EMT sends 0 m or a few, with minutes left. */
    WAITING_TO_START,

    /** EMT answers, but not about this bus. */
    MISSING,

    ARRIVED,
}

/**
 * A bus being followed to a stop, one answer after another. The numbers behind the thresholds are
 * in docs/DECISIONS.md: EMT's meters go up in one of every nine answers, usually by about 35 m.
 *
 * @property reading The last thing EMT said about the bus.
 * @property markerMeters Where to draw the bus, in meters left; null when it must not be drawn. It
 * only goes down, except when [relocations] changes.
 * @property relocations How many times the bus was somewhere else than drawn. A new value means
 * "put it there", not "drive it there".
 */
data class LiveBusTrack(
    val status: LiveBusStatus = LiveBusStatus.SEARCHING,
    val reading: BusReading? = null,
    val markerMeters: Int? = null,
    val relocations: Int = 0,
) {
    /**
     * The track after a new answer.
     *
     * @param next What it says about the bus, or null if the bus is not in it.
     * @param lineStartsAtStop See [RouteToStop.startsAtStop].
     */
    fun next(next: BusReading?, lineStartsAtStop: Boolean = false): LiveBusTrack = when {
        status == LiveBusStatus.ARRIVED -> this
        next == null -> withoutBus(lineStartsAtStop)
        next.isWaitingToStart(lineStartsAtStop) ->
            copy(status = LiveBusStatus.WAITING_TO_START, reading = next, markerMeters = null)
        next.isAtStop() -> arrived(next)
        else -> moveTo(next)
    }

    private fun moveTo(next: BusReading): LiveBusTrack {
        val drawn = markerMeters ?: next.metersLeft
        val isElsewhere = next.metersLeft - drawn > MAX_HELD_RISE_METERS
        return copy(
            status = LiveBusStatus.APPROACHING,
            reading = next,
            // A small rise is noise: the bus waits where it is until the meters go below it again.
            markerMeters = if (isElsewhere) next.metersLeft else minOf(drawn, next.metersLeft),
            relocations = if (isElsewhere) relocations + 1 else relocations,
        )
    }

    /** EMT often drops a bus just before it gets to the stop. Further away, nobody knows. */
    private fun withoutBus(lineStartsAtStop: Boolean): LiveBusTrack {
        val last = reading
        val wasArriving = status == LiveBusStatus.APPROACHING && !lineStartsAtStop && last?.secondsLeft != null &&
            last.metersLeft <= ALMOST_THERE_METERS && last.secondsLeft <= ALMOST_THERE_SECONDS
        return if (wasArriving) arrived(last) else copy(status = LiveBusStatus.MISSING)
    }

    private fun arrived(last: BusReading) = copy(status = LiveBusStatus.ARRIVED, reading = last, markerMeters = 0)

    private fun BusReading.isAtStop() =
        metersLeft <= AT_STOP_METERS && secondsLeft != null && secondsLeft <= ALMOST_THERE_SECONDS

    private fun BusReading.isWaitingToStart(lineStartsAtStop: Boolean): Boolean {
        // It was waiting at the last answer: a countdown reaching zero is a departure, not an arrival.
        val wasWaiting = reading != null && markerMeters == null
        if (metersLeft <= AT_STOP_METERS && (lineStartsAtStop || wasWaiting || secondsLeft == null)) return true
        return secondsLeft != null && secondsLeft > MOVING_SECONDS && metersLeft < secondsLeft * MIN_METERS_PER_SECOND
    }

    companion object {
        /** The biggest rise seen in the last three minutes of 22 daytime buses was 91 m. */
        const val MAX_HELD_RISE_METERS = 100

        const val AT_STOP_METERS = 20
        const val ALMOST_THERE_METERS = 100
        const val ALMOST_THERE_SECONDS = 30

        /** Slower than this, with more than [MOVING_SECONDS] left, is a bus that is not driving yet. */
        const val MIN_METERS_PER_SECOND = 0.5
        const val MOVING_SECONDS = 60
    }
}
