package com.alvarogg.bip.feature.nearby.component

import com.alvarogg.bip.core.model.Coordinates

/**
 * True when the map has moved far enough from the last search to offer a new one, and is close
 * enough for a 500 m radius to fill a good part of the screen.
 */
internal fun shouldOfferAreaSearch(cameraCenter: Coordinates, searchCenter: Coordinates, zoom: Float): Boolean =
    zoom >= MIN_SEARCH_ZOOM && cameraCenter.distanceTo(searchCenter) > MIN_MOVE_METERS

private const val MIN_SEARCH_ZOOM = 14f
private const val MIN_MOVE_METERS = 250
