package com.example.morningbriefing.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceWatchDao {
    @Query("SELECT * FROM price_watches ORDER BY isActive DESC, id DESC")
    fun observeAll(): Flow<List<PriceWatchEntity>>

    @Query("SELECT * FROM price_watches WHERE isActive = 1 ORDER BY id ASC")
    suspend fun getActive(): List<PriceWatchEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PriceWatchEntity): Long

    @Query(
        "UPDATE price_watches SET lastPriceCzk = :priceCzk, lastCurrency = :currency, " +
            "lastCheckedAtMillis = :checkedAtMillis WHERE id = :id"
    )
    suspend fun updatePriceSnapshot(
        id: Long,
        priceCzk: Double,
        currency: String,
        checkedAtMillis: Long
    )

    @Query("UPDATE price_watches SET isActive = :isActive WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean)

    @Query("DELETE FROM price_watches WHERE id = :id")
    suspend fun deleteById(id: Long)
}
