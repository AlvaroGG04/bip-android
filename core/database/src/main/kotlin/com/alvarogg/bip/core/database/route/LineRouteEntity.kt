package com.alvarogg.bip.core.database.route

import androidx.room.ColumnInfo
import androidx.room.Entity

/** A copy of EMT's route of a line in one direction. */
@Entity(tableName = "line_routes", primaryKeys = ["line_code", "direction"])
data class LineRouteEntity(
    @ColumnInfo(name = "line_code")
    val lineCode: String,
    val direction: String,
    /** "latitude,longitude" pairs separated by spaces. Always read whole, so it is one column. */
    val points: String,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "saved_at")
    val savedAt: Long,
)
