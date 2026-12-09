package com.alvarogg.bip.core.model

/**
 * A bus stop.
 *
 * @property id Stop number as printed on the stop sign, e.g. "72".
 * @property name Human-readable name of the stop.
 */
data class Stop(
    val id: String,
    val name: String,
)
