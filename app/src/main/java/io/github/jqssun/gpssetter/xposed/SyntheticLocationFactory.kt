package io.github.jqssun.gpssetter.xposed

import android.location.Location
import android.os.SystemClock

internal data class SyntheticLocationMetadata(
    val timeMillis: Long,
    val elapsedRealtimeNanos: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val altitudeMeters: Double = 0.0,
    val speedMetersPerSecond: Float = 0F,
    val speedAccuracyMetersPerSecond: Float = 0F
) {
    fun applyTo(location: Location) {
        location.time = timeMillis
        location.elapsedRealtimeNanos = elapsedRealtimeNanos
        location.latitude = latitude
        location.longitude = longitude
        location.accuracy = accuracyMeters
        location.altitude = altitudeMeters
        location.speed = speedMetersPerSecond
        location.speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond
    }

    companion object {
        fun capture(
            latitude: Double,
            longitude: Double,
            accuracyMeters: Float,
            wallClockMillis: () -> Long = { System.currentTimeMillis() },
            monotonicClockNanos: () -> Long = { SystemClock.elapsedRealtimeNanos() }
        ) = SyntheticLocationMetadata(
            timeMillis = wallClockMillis(),
            elapsedRealtimeNanos = monotonicClockNanos(),
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters
        )
    }
}

internal object SyntheticLocationFactory {
    fun create(
        provider: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float,
        origin: Location? = null,
        copyOrigin: Boolean = false
    ): Location {
        val location = if (origin != null && copyOrigin) {
            Location(origin)
        } else {
            Location(origin?.provider ?: provider)
        }
        if (origin != null && !copyOrigin) {
            location.bearing = origin.bearing
            location.bearingAccuracyDegrees = origin.bearingAccuracyDegrees
            location.verticalAccuracyMeters = origin.verticalAccuracyMeters
        }
        SyntheticLocationMetadata.capture(latitude, longitude, accuracyMeters).applyTo(location)
        return location
    }
}
