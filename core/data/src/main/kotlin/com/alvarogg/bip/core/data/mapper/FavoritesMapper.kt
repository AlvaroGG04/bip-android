package com.alvarogg.bip.core.data.mapper

import com.alvarogg.bip.core.database.favorite.FavoriteStopEntity
import com.alvarogg.bip.core.model.FavoriteStop
import com.alvarogg.bip.core.model.Stop

internal fun FavoriteStopEntity.toFavoriteStop() = FavoriteStop(
    stop = Stop(id = stopId, name = name),
    savedAtMillis = savedAt,
)

internal fun FavoriteStop.toEntity() = FavoriteStopEntity(
    stopId = stop.id,
    name = stop.name,
    savedAt = savedAtMillis,
)
