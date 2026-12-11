package com.example.morningbriefing.domain.model

enum class AlertCategory {
    PACKAGE,
    PRICE
}

data class PackageAlert(
    val id: Long,
    val sourcePackage: String,
    val sourceAppName: String,
    val category: AlertCategory,
    val title: String,
    val text: String,
    val capturedAtMillis: Long,
    val isRead: Boolean
)
