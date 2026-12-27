package com.alvarogg.bip.core.database.route

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert

@Dao
interface LineRouteDao {

    @Query("SELECT * FROM line_routes WHERE line_code = :lineCode AND direction = :direction")
    suspend fun find(lineCode: String, direction: String): LineRouteEntity?

    @Upsert
    suspend fun upsert(routes: List<LineRouteEntity>)
}
