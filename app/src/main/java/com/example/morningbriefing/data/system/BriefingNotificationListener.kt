package com.example.morningbriefing.data.system

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.morningbriefing.data.repository.AlertRepository
import com.example.morningbriefing.domain.model.AlertCategory
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.security.MessageDigest
import javax.inject.Inject

data class MatchedAlert(
    val sourcePackage: String,
    val sourceAppName: String,
    val category: AlertCategory,
    val title: String,
    val text: String,
    val dedupKey: String
)

object NotificationAlertMatcher {
    private val carrierPackageLabels = mapOf(
        "cz.zasilkovna.app" to "Zásilkovna",
        "cz.ceskaposta.balikovna" to "Balíkovna",
        "cz.ppl.mojepp" to "PPL",
        "cz.ppl.parcelshop" to "PPL",
        "cz.alza.eshop" to "Alza",
        "com.dpd" to "DPD"
    )

    private val smsAndMailPackages = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.google.android.gm",
        "com.miui.mms",
        "com.xiaomi.midrop"
    )

    private val packageKeywords = listOf(
        "balík", "balik", "zásilka", "zasilka", "doručení", "doruceni",
        "vyzvednutí", "vyzvednuti", "box", "kurýr", "kuryr",
        "z-box", "alzabox", "balíkovna", "balikovna", "uložena", "ulozena"
    )

    private val priceKeywords = listOf(
        "sleva", "cena klesla", "zlevněno", "zlevneno", "akční cena", "akcni cena"
    )

    fun match(packageName: String, title: String, text: String): MatchedAlert? {
        val cleanTitle = title.trim()
        val cleanText = text.trim()
        val combined = "$cleanTitle $cleanText".trim()
        if (combined.isBlank()) return null

        val normalizedPackage = packageName.lowercase()
        val matchedCarrierLabel = carrierPackageLabels.entries.firstOrNull { (pkgPrefix, _) ->
            normalizedPackage == pkgPrefix || normalizedPackage.startsWith("$pkgPrefix.") ||
                (pkgPrefix == "com.dpd" && normalizedPackage.startsWith("com.dpd"))
        }?.value

        val isSmsOrMail = smsAndMailPackages.contains(normalizedPackage) ||
            normalizedPackage.contains("messaging") ||
            normalizedPackage.contains("mail")

        val lowerCombined = combined.lowercase()
        val hasPriceKeyword = priceKeywords.any { lowerCombined.contains(it) }
        val hasPackageKeyword = packageKeywords.any { lowerCombined.contains(it) }

        if (matchedCarrierLabel == null && !isSmsOrMail) {
            return null
        }

        if (!hasPackageKeyword && !hasPriceKeyword) {
            // Even for carrier apps, ignore purely promotional noise unless it looks like a delivery/price notice
            if (matchedCarrierLabel == null) return null
            if (!lowerCombined.contains("kód") && !lowerCombined.contains("kod") &&
                !lowerCombined.contains("č.") && !lowerCombined.contains("výdej")
            ) {
                return null
            }
        }

        val category = if (hasPriceKeyword && !hasPackageKeyword) {
            AlertCategory.PRICE
        } else {
            AlertCategory.PACKAGE
        }

        val appName = matchedCarrierLabel ?: when {
            normalizedPackage.contains("gm") -> "Gmail"
            normalizedPackage.contains("messaging") || normalizedPackage.contains("mms") -> "Zprávy SMS"
            else -> packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }

        val effectiveTitle = cleanTitle.ifBlank { appName }
        val effectiveText = cleanText.ifBlank { effectiveTitle }
        val dedupKey = sha256("$normalizedPackage|${effectiveTitle.lowercase()}|${effectiveText.lowercase()}")

        return MatchedAlert(
            sourcePackage = packageName,
            sourceAppName = appName,
            category = category,
            title = effectiveTitle,
            text = effectiveText,
            dedupKey = dedupKey
        )
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }
}

@AndroidEntryPoint
class BriefingNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var alertRepository: AlertRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusNotification = sbn ?: return
        val pkg = statusNotification.packageName ?: return
        if (pkg == applicationContext.packageName) return

        val extras = statusNotification.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val bodyText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val resolvedText = bigText.ifBlank { bodyText }

        val matched = NotificationAlertMatcher.match(
            packageName = pkg,
            title = title,
            text = resolvedText
        ) ?: return

        val postedAt = statusNotification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        serviceScope.launch {
            alertRepository.saveCapturedAlert(
                dedupKey = matched.dedupKey,
                sourcePackage = matched.sourcePackage,
                sourceAppName = matched.sourceAppName,
                category = matched.category,
                title = matched.title,
                text = matched.text,
                capturedAtMillis = postedAt
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
