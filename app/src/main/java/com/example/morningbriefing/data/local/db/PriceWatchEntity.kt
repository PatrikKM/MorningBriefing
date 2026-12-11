package com.example.morningbriefing.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "price_watches")
data class PriceWatchEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val productName: String,
    val productUrl: String,
    val targetPriceCzk: Double,
    val lastPriceCzk: Double?,
    val lastCurrency: String,
    val lastCheckedAtMillis: Long?,
    val isActive: Boolean
)
