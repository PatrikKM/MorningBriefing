package com.example.morningbriefing.data.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceLocationMathTest {

    @Test
    fun `distanceMeters computes realistic distance between Prague and Brno`() {
        val dist = DeviceLocationProvider.distanceMeters(
            lat1 = 50.0755,
            lon1 = 14.4378,
            lat2 = 49.1951,
            lon2 = 16.6068
        )
        // Roughly ~185 km
        assertTrue("Expected ~185km, got $dist", dist in 180_000.0..192_000.0)
    }

    @Test
    fun `distanceMeters returns zero for identical coordinates`() {
        val dist = DeviceLocationProvider.distanceMeters(50.0, 14.0, 50.0, 14.0)
        assertEquals(0.0, dist, 0.01)
    }

    @Test
    fun `parseNominatimLocality extracts city or town`() {
        val raw = """
            {
              "address": {
                "town": "Český Krumlov",
                "country": "Česko"
              }
            }
        """.trimIndent()
        assertEquals("Český Krumlov", DeviceLocationProvider.parseNominatimLocality(raw))
        assertNull(DeviceLocationProvider.parseNominatimLocality("{}"))
    }
}
