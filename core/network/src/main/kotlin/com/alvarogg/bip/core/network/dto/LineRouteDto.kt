package com.alvarogg.bip.core.network.dto

import com.alvarogg.bip.core.network.serialization.EmtLenientStringSerializer
import kotlinx.serialization.Serializable

/**
 * Answer of the route endpoint. It has its own envelope because its `data` is one object, not the
 * list of [EmtResponseDto].
 */
@Serializable
data class LineRouteResponseDto(
    @Serializable(with = EmtLenientStringSerializer::class)
    val code: String,
    val data: LineRouteDto? = null,
)

@Serializable
data class LineRouteDto(
    val itinerary: ItineraryDto? = null,
)

/** The streets of the line towards each of its ends. */
@Serializable
data class ItineraryDto(
    val toA: RouteFeaturesDto? = null,
    val toB: RouteFeaturesDto? = null,
)

/** GeoJSON collection: consecutive pieces of the route, in the order the bus follows them. */
@Serializable
data class RouteFeaturesDto(
    val features: List<RouteFeatureDto> = emptyList(),
)

@Serializable
data class RouteFeatureDto(
    val geometry: MultiLineDto? = null,
)

/** GeoJSON `MultiLineString`: lines made of `[longitude, latitude]` points. */
@Serializable
data class MultiLineDto(
    val coordinates: List<List<List<Double>>> = emptyList(),
)
