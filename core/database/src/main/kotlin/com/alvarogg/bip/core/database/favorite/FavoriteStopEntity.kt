package com.alvarogg.bip.core.database.favorite

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_stops")
data class FavoriteStopEntity(
    @PrimaryKey
    @ColumnInfo(name = "stop_id")
    val stopId: String,
    val name: String,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "saved_at")
    val savedAt: Long,
)
