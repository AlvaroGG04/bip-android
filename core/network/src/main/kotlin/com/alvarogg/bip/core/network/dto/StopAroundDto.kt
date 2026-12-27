package com.alvarogg.bip.core.network.dto

import com.alvarogg.bip.core.network.serialization.EmtLenientStringSerializer
import kotlinx.serialization.Serializable

/** One element of `data` in a stops-around-a-point response. EMT sorts them by distance. */
@Serializable
data class StopAroundDto(
    /** Sent as a JSON number although the docs say String. */
    @Serializable(with = EmtLenientStringSerializer::class)
    val stopId: String,
    val stopName: String = "",
    /** Not in the EMT docs but sent live: street address padded with spaces. */
    val address: String? = null,
    val geometry: GeometryDto? = null,
    /** Meters from the requested point to the stop. */
    val metersToPoint: Int? = null,
    val lines: List<StopLineDto> = emptyList(),
)

/** GeoJSON point: `coordinates` is `[longitude, latitude]`, in that order. */
@Serializable
data class GeometryDto(
    val type: String = "",
    val coordinates: List<Double> = emptyList(),
)

/** A line calling at the stop, in one direction. */
@Serializable
data class StopLineDto(
    /** Public label, e.g. "27" or "001". Not the internal `line` code ("027", "361"). */
    @Serializable(with = EmtLenientStringSerializer::class)
    val label: String,
    /** Terminus A of the line. */
    val nameA: String = "",
    /** Terminus B of the line. */
    val nameB: String = "",
    /** Which terminus the line heads to from this stop: "A" or "B". */
    val to: String = "",
    /** Internal code, which the route endpoint asks for: "027" for line 27, "361" for line 001. */
    @Serializable(with = EmtLenientStringSerializer::class)
    val line: String? = null,
)
