package com.alvarogg.bip.core.database.scan

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CardScanDao {

    @Query("SELECT * FROM card_scans ORDER BY scanned_at DESC, id DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<CardScanEntity>>

    @Insert
    suspend fun insert(scan: CardScanEntity)

    @Query("DELETE FROM card_scans")
    suspend fun deleteAll()
}
