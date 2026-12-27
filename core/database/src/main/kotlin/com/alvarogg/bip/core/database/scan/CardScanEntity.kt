package com.alvarogg.bip.core.database.scan

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "card_scans")
data class CardScanEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** Epoch milliseconds. */
    @ColumnInfo(name = "scanned_at")
    val scannedAt: Long,
    /** Technology names separated by commas. */
    val technologies: String,
    /** Salted hash; the UID itself must never get here. */
    @ColumnInfo(name = "uid_hash")
    val uidHash: String,
)
