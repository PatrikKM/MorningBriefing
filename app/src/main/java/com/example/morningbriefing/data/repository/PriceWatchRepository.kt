package com.example.morningbriefing.data.repository

import com.example.morningbriefing.data.local.db.PriceWatchDao
import com.example.morningbriefing.data.local.db.PriceWatchEntity
import com.example.morningbriefing.data.remote.scraper.PriceScraper
import com.example.morningbriefing.domain.model.PriceAlert
import com.example.morningbriefing.domain.model.PriceWatchItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface PriceWatchRepository {
    fun observeAll(): Flow<List<PriceWatchItem>>
    suspend fun addWatch(productName: String, productUrl: String, targetPriceCzk: Double)
    suspend fun setActive(id: Long, isActive: Boolean)
    suspend fun deleteWatch(id: Long)
    suspend fun checkAllActivePrices(): List<PriceAlert>
}

@Singleton
class PriceWatchRepositoryImpl @Inject constructor(
    private val priceWatchDao: PriceWatchDao,
    private val priceScraper: PriceScraper
) : PriceWatchRepository {

    override fun observeAll(): Flow<List<PriceWatchItem>> {
        return priceWatchDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun addWatch(
        productName: String,
        productUrl: String,
        targetPriceCzk: Double
    ) {
        val cleanName = productName.trim()
        val cleanUrl = productUrl.trim()
        if (cleanName.isBlank() || !cleanUrl.startsWith("https://") || targetPriceCzk <= 0.0) {
            return
        }
        priceWatchDao.insert(
            PriceWatchEntity(
                productName = cleanName,
                productUrl = cleanUrl,
                targetPriceCzk = targetPriceCzk,
                lastPriceCzk = null,
                lastCurrency = "CZK",
                lastCheckedAtMillis = null,
                isActive = true
            )
        )
    }

    override suspend fun setActive(id: Long, isActive: Boolean) {
        priceWatchDao.setActive(id, isActive)
    }

    override suspend fun deleteWatch(id: Long) {
        priceWatchDao.deleteById(id)
    }

    override suspend fun checkAllActivePrices(): List<PriceAlert> {
        val activeWatches = priceWatchDao.getActive()
        val drops = mutableListOf<PriceAlert>()
        val now = System.currentTimeMillis()

        for (watch in activeWatches) {
            val extracted = runCatching { priceScraper.fetchPrice(watch.productUrl) }.getOrNull()
                ?: continue
            priceWatchDao.updatePriceSnapshot(
                id = watch.id,
                priceCzk = extracted.price,
                currency = extracted.currency,
                checkedAtMillis = now
            )
            if (extracted.price <= watch.targetPriceCzk) {
                drops.add(
                    PriceAlert(
                        watchId = watch.id,
                        productName = watch.productName,
                        productUrl = watch.productUrl,
                        currentPriceCzk = extracted.price,
                        targetPriceCzk = watch.targetPriceCzk,
                        currency = extracted.currency
                    )
                )
            }
        }
        return drops
    }

    private fun PriceWatchEntity.toDomain(): PriceWatchItem = PriceWatchItem(
        id = id,
        productName = productName,
        productUrl = productUrl,
        targetPriceCzk = targetPriceCzk,
        lastPriceCzk = lastPriceCzk,
        lastCurrency = lastCurrency,
        lastCheckedAtMillis = lastCheckedAtMillis,
        isActive = isActive
    )
}
