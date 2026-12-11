package com.example.morningbriefing.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.morningbriefing.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val localityName: String?,
    val accuracyMeters: Float?,
    val timestampMillis: Long
)

@Singleton
class DeviceLocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val locationManager: LocationManager,
    private val okHttpClient: OkHttpClient,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun hasBackgroundLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun fetchCurrentLocation(): DeviceLocation? {
        if (!hasLocationPermission()) return null

        val freshFix = requestFreshFix(LocationManager.FUSED_PROVIDER, FUSED_FIX_TIMEOUT_MS)
            ?: requestFreshFix(LocationManager.GPS_PROVIDER, FALLBACK_FIX_TIMEOUT_MS)
            ?: requestFreshFix(LocationManager.NETWORK_PROVIDER, FALLBACK_FIX_TIMEOUT_MS)

        val resolvedLocation = freshFix ?: getFreshestLastKnownLocation() ?: return null
        val locality = reverseGeocodeLocality(
            latitude = resolvedLocation.latitude,
            longitude = resolvedLocation.longitude
        )

        return DeviceLocation(
            latitude = resolvedLocation.latitude,
            longitude = resolvedLocation.longitude,
            localityName = locality,
            accuracyMeters = if (resolvedLocation.hasAccuracy()) resolvedLocation.accuracy else null,
            timestampMillis = resolvedLocation.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        )
    }

    fun observeLocationUpdates(
        minTimeMs: Long = 15_000L,
        minDistanceMeters: Float = 500f
    ): Flow<DeviceLocation> = callbackFlow {
        if (!hasLocationPermission()) {
            close()
            return@callbackFlow
        }

        val providers = selectAvailableProviders()
        if (providers.isEmpty()) {
            close()
            return@callbackFlow
        }

        val listener = LocationListener { location ->
            trySend(
                DeviceLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    localityName = null,
                    accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                    timestampMillis = location.time.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
            )
        }

        var registeredAny = false
        for (provider in providers) {
            try {
                locationManager.requestLocationUpdates(
                    provider,
                    minTimeMs,
                    minDistanceMeters,
                    listener,
                    Looper.getMainLooper()
                )
                registeredAny = true
            } catch (_: SecurityException) {
                // Permission revoked mid-flight
            } catch (_: IllegalArgumentException) {
                // Provider unavailable on this device
            }
        }

        if (!registeredAny) {
            close()
            return@callbackFlow
        }

        awaitClose {
            runCatching { locationManager.removeUpdates(listener) }
        }
    }

    suspend fun reverseGeocodeLocality(latitude: Double, longitude: Double): String? {
        val fromAndroidGeocoder = resolveViaAndroidGeocoder(latitude, longitude)
        if (!fromAndroidGeocoder.isNullOrBlank()) return fromAndroidGeocoder
        return resolveViaNominatim(latitude, longitude)
    }

    private suspend fun requestFreshFix(provider: String, timeoutMs: Long): Location? {
        val isEnabled = runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        if (!isEnabled) return null

        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }

                try {
                    locationManager.getCurrentLocation(
                        provider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }

    private fun getFreshestLastKnownLocation(): Location? {
        val candidates = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return candidates.mapNotNull { provider ->
            try {
                locationManager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }.maxByOrNull { it.time }
    }

    private fun selectAvailableProviders(): List<String> {
        val preferred = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )
        return preferred.filter { provider ->
            runCatching { locationManager.allProviders.contains(provider) }.getOrDefault(false)
        }
    }

    private suspend fun resolveViaAndroidGeocoder(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("cs-CZ"))

        return withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { continuation ->
                    try {
                        geocoder.getFromLocation(
                            latitude,
                            longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    if (continuation.isActive) {
                                        continuation.resume(extractBestLocality(addresses.firstOrNull()))
                                    }
                                }

                                override fun onError(errorMessage: String?) {
                                    if (continuation.isActive) {
                                        continuation.resume(null)
                                    }
                                }
                            }
                        )
                    } catch (_: Exception) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            } else {
                withContext(ioDispatcher) {
                    runCatching {
                        @Suppress("DEPRECATION")
                        val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                        extractBestLocality(addresses?.firstOrNull())
                    }.getOrNull()
                }
            }
        }
    }

    private suspend fun resolveViaNominatim(latitude: Double, longitude: Double): String? {
        val latStr = String.format(Locale.ROOT, "%.5f", latitude)
        val lonStr = String.format(Locale.ROOT, "%.5f", longitude)
        val url = "https://nominatim.openstreetmap.org/reverse" +
            "?format=jsonv2&lat=$latStr&lon=$lonStr&accept-language=cs&zoom=10"

        return withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            withContext(ioDispatcher) {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "RanniHlasic/1.1.0 (Android; offline-briefing)")
                    .build()
                try {
                    okHttpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@withContext null
                        val body = response.body?.string() ?: return@withContext null
                        parseNominatimLocality(body)
                    }
                } catch (_: IOException) {
                    null
                } catch (_: IllegalArgumentException) {
                    null
                }
            }
        }
    }

    companion object {
        private const val FUSED_FIX_TIMEOUT_MS = 5_000L
        private const val FALLBACK_FIX_TIMEOUT_MS = 3_000L
        private const val GEOCODER_TIMEOUT_MS = 4_000L
        private const val EARTH_RADIUS_METERS = 6_371_000.0

        private val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        private fun extractBestLocality(address: Address?): String? {
            if (address == null) return null
            return listOf(
                address.locality,
                address.subLocality,
                address.subAdminArea,
                address.adminArea
            ).firstNotNullOfOrNull { it?.trim()?.takeIf { candidate -> candidate.isNotBlank() } }
        }

        fun parseNominatimLocality(rawJson: String): String? {
            return runCatching {
                val root = json.parseToJsonElement(rawJson).jsonObject
                val address = root["address"]?.jsonObject ?: return null
                listOf("city", "town", "village", "municipality", "county", "state")
                    .firstNotNullOfOrNull { key ->
                        address[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                    }
            }.getOrNull()
        }

        fun distanceMeters(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val radLat1 = Math.toRadians(lat1)
            val radLat2 = Math.toRadians(lat2)

            val a = sin(dLat / 2.0).pow(2) +
                cos(radLat1) * cos(radLat2) * sin(dLon / 2.0).pow(2)
            val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
            return EARTH_RADIUS_METERS * c
        }
    }
}
