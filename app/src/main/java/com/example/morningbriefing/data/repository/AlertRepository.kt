package com.example.morningbriefing.data.repository

import com.example.morningbriefing.data.local.db.CapturedAlertDao
import com.example.morningbriefing.data.local.db.CapturedAlertEntity
import com.example.morningbriefing.domain.model.AlertCategory
import com.example.morningbriefing.domain.model.PackageAlert
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

interface AlertRepository {
    fun observeAlerts(): Flow<List<PackageAlert>>
    suspend fun getUnreadAlertsSince(sinceMillis: Long): List<PackageAlert>
    suspend fun saveCapturedAlert(
        dedupKey: String,
        sourcePackage: String,
        sourceAppName: String,
        category: AlertCategory,
        title: String,
        text: String,
        capturedAtMillis: Long
    )
    suspend fun markAllRead()
    suspend fun markRead(ids: List<Long>)
    suspend fun deleteAlert(id: Long)
    suspend fun clearAllAlerts()
}

@Singleton
class AlertRepositoryImpl @Inject constructor(
    private val capturedAlertDao: CapturedAlertDao
) : AlertRepository {

    override fun observeAlerts(): Flow<List<PackageAlert>> {
        return capturedAlertDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getUnreadAlertsSince(sinceMillis: Long): List<PackageAlert> {
        return capturedAlertDao.getUnreadSince(sinceMillis).map { it.toDomain() }
    }

    override suspend fun saveCapturedAlert(
        dedupKey: String,
        sourcePackage: String,
        sourceAppName: String,
        category: AlertCategory,
        title: String,
        text: String,
        capturedAtMillis: Long
    ) {
        capturedAlertDao.insertIgnore(
            CapturedAlertEntity(
                dedupKey = dedupKey,
                sourcePackage = sourcePackage,
                sourceAppName = sourceAppName,
                category = category.name,
                title = title,
                text = text,
                capturedAtMillis = capturedAtMillis,
                isRead = false
            )
        )
    }

    override suspend fun markAllRead() {
        capturedAlertDao.markAllRead()
    }

    override suspend fun markRead(ids: List<Long>) {
        if (ids.isEmpty()) return
        capturedAlertDao.markRead(ids)
    }

    override suspend fun deleteAlert(id: Long) {
        capturedAlertDao.deleteById(id)
    }

    override suspend fun clearAllAlerts() {
        capturedAlertDao.deleteAll()
    }

    private fun CapturedAlertEntity.toDomain(): PackageAlert {
        val parsedCategory = runCatching { AlertCategory.valueOf(category) }
            .getOrDefault(AlertCategory.PACKAGE)
        return PackageAlert(
            id = id,
            sourcePackage = sourcePackage,
            sourceAppName = sourceAppName,
            category = parsedCategory,
            title = title,
            text = text,
            capturedAtMillis = capturedAtMillis,
            isRead = isRead
        )
    }
}
