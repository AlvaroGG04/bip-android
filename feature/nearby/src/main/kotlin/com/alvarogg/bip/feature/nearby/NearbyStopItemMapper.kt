package com.alvarogg.bip.feature.nearby

import com.alvarogg.bip.core.model.NearbyStop

internal fun NearbyStop.toNearbyStopItem(): NearbyStopItem = NearbyStopItem(
    stopId = stop.id,
    name = stop.name,
    address = address,
    coordinates = coordinates,
    distanceMeters = distanceMeters,
    lines = lines.map { it.label }.distinct(),
)
