package com.example.morningbriefing.domain.model

data class PriceWatchItem(
    val id: Long,
    val productName: String,
    val productUrl: String,
    val targetPriceCzk: Double,
    val lastPriceCzk: Double?,
    val lastCurrency: String,
    val lastCheckedAtMillis: Long?,
    val isActive: Boolean
) {
    val isPriceDropped: Boolean
        get() = lastPriceCzk != null && lastPriceCzk <= targetPriceCzk
}

data class PriceAlert(
    val watchId: Long,
    val productName: String,
    val productUrl: String,
    val currentPriceCzk: Double,
    val targetPriceCzk: Double,
    val currency: String
)
