package com.example.morningbriefing.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "captured_alerts",
    indices = [Index(value = ["dedupKey"], unique = true)]
)
data class CapturedAlertEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dedupKey: String,
    val sourcePackage: String,
    val sourceAppName: String,
    val category: String,
    val title: String,
    val text: String,
    val capturedAtMillis: Long,
    val isRead: Boolean
)
