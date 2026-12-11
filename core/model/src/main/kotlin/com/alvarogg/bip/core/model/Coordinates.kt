package com.alvarogg.bip.core.model

/** A point on Earth in WGS84 degrees, as GPS and EMT use them. */
data class Coordinates(
    val latitude: Double,
    val longitude: Double,
)
