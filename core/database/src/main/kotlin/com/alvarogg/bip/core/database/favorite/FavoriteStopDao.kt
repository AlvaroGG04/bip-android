package com.alvarogg.bip.core.database.favorite

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteStopDao {

    /** First saved first; the id breaks ties so the order never jumps. */
    @Query("SELECT * FROM favorite_stops ORDER BY saved_at, stop_id")
    fun observeAll(): Flow<List<FavoriteStopEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_stops WHERE stop_id = :stopId)")
    suspend fun exists(stopId: String): Boolean

    @Upsert
    suspend fun upsert(favorite: FavoriteStopEntity)

    @Query("DELETE FROM favorite_stops WHERE stop_id = :stopId")
    suspend fun delete(stopId: String)
}
