package com.example.map

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
)

object GeoUtils {
    // Default anchor: Koramangala 4th Block, Bengaluru
    val KORAMANGALA_DEFAULT = GeoPoint(12.9352, 77.6245)

    // Strict local-only discovery radius (5 kilometers)
    const val MAX_DISCOVERY_RADIUS_METERS = 5_000.0

    // Default retention window for automatic cleanup of old local data (7 days)
    const val LOCAL_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val TILE_SIZE = 256.0

    fun isWithinDiscoveryRadius(user: GeoPoint, target: GeoPoint): Boolean =
        distanceMeters(user, target) <= MAX_DISCOVERY_RADIUS_METERS

    fun distanceMeters(a: GeoPoint, b: GeoPoint): Double {
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2.0).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2.0).pow(2)
        val c = 2.0 * atan2(sqrt(h), sqrt((1.0 - h).coerceAtLeast(0.0)))
        return EARTH_RADIUS_METERS * c
    }

    /**
     * Returns a GeoPoint offset by (northMeters, eastMeters) from origin.
     */
    fun offsetMeters(origin: GeoPoint, northMeters: Double, eastMeters: Double): GeoPoint {
        val dLat = (northMeters / EARTH_RADIUS_METERS) * (180.0 / PI)
        val cosLat = cos(Math.toRadians(origin.latitude)).coerceAtLeast(0.01)
        val dLon = (eastMeters / (EARTH_RADIUS_METERS * cosLat)) * (180.0 / PI)
        return GeoPoint(origin.latitude + dLat, origin.longitude + dLon)
    }

    /**
     * World pixel coordinates in Web Mercator projection at the given zoom level.
     */
    fun latLngToWorldPx(point: GeoPoint, zoom: Double): Pair<Double, Double> {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val x = ((point.longitude + 180.0) / 360.0) * scale
        val clampedLat = point.latitude.coerceIn(-85.0511, 85.0511)
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    fun worldPxToLatLng(worldX: Double, worldY: Double, zoom: Double): GeoPoint {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val lon = (worldX / scale) * 360.0 - 180.0
        val n = PI - 2.0 * PI * (worldY / scale)
        val lat = Math.toDegrees(atan2(0.5 * (kotlin.math.exp(n) - kotlin.math.exp(-n)), 1.0))
        return GeoPoint(lat.coerceIn(-85.0511, 85.0511), lon.coerceIn(-180.0, 180.0))
    }

    fun metersPerPixel(latitude: Double, zoom: Double): Double {
        return 156543.03392 * cos(Math.toRadians(latitude)) / 2.0.pow(zoom)
    }

    fun formatDistance(meters: Double): String {
        return when {
            meters < 1000.0 -> "${meters.roundToInt().coerceAtLeast(1)}m"
            else -> String.format(java.util.Locale.US, "%.1fkm", meters / 1000.0)
        }
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(java.util.Locale.US, "%d:%02d", m, s)
    }

    fun formatExpiry(expiresAtMs: Long?, nowMs: Long = System.currentTimeMillis()): String {
        if (expiresAtMs == null) return "Capsule"
        val remainingMs = expiresAtMs - nowMs
        if (remainingMs <= 0L) return "Expired"
        val minutes = remainingMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            days >= 1L -> "${days}d left"
            hours >= 1L -> "${hours}h left"
            else -> "${minutes.coerceAtLeast(1)}m left"
        }
    }

    fun formatTimeAgo(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diffMin = ((nowMs - timestampMs).coerceAtLeast(0L)) / 60_000L
        val hours = diffMin / 60L
        val days = hours / 24L
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            hours < 24L -> "${hours}h ago"
            else -> "${days}d ago"
        }
    }

    fun lerp(start: GeoPoint, end: GeoPoint, fraction: Double): GeoPoint {
        val f = fraction.coerceIn(0.0, 1.0)
        return GeoPoint(
            latitude = start.latitude + (end.latitude - start.latitude) * f,
            longitude = start.longitude + (end.longitude - start.longitude) * f,
        )
    }
}
