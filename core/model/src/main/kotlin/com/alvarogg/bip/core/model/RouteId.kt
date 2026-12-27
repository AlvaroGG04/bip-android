package com.alvarogg.bip.core.model

/**
 * Identifies the streets a line follows in one direction.
 *
 * @property lineCode EMT's internal code of the line, not the label riders see: "001" is line 1,
 * while the line labelled "001" is "361".
 */
data class RouteId(
    val lineCode: String,
    val direction: RouteDirection,
)

/** EMT names the two ends of a line A and B; this is the end the bus is heading to. */
enum class RouteDirection { TO_A, TO_B }
