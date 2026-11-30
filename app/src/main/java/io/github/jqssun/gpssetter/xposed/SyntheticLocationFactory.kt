package io.github.jqssun.gpssetter.xposed

import android.location.Location
import android.os.SystemClock
import de.robv.android.xposed.XposedBridge
import org.lsposed.hiddenapibypass.HiddenApiBypass
import kotlin.math.PI
import kotlin.math.sin

internal class AltitudeVariation(
    private val firstPeriodSeconds: Double = 23.0,
    private val secondPeriodSeconds: Double = 37.0,
    private val firstPhaseRadians: Double = 0.0,
    private val secondPhaseRadians: Double = 1.7
) {
    private var previousOffsetMeters = 0.0

    @Synchronized
    fun apply(baseAltitudeMeters: Double, elapsedRealtimeNanos: Long): Double {
        val seconds = elapsedRealtimeNanos / 1_000_000_000.0
        val offsetMeters =
            0.4 * sin(2.0 * PI * seconds / firstPeriodSeconds + firstPhaseRadians) +
                0.2 * sin(2.0 * PI * seconds / secondPeriodSeconds + secondPhaseRadians)
        val stableBaseAltitude = baseAltitudeMeters - previousOffsetMeters
        previousOffsetMeters = offsetMeters
        return stableBaseAltitude + offsetMeters
    }
}

internal data class SyntheticLocationMetadata(
    val timeMillis: Long,
    val elapsedRealtimeNanos: Long,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val altitudeMeters: Double = 0.0,
    val speedMetersPerSecond: Float = 0F,
    val speedAccuracyMetersPerSecond: Float = 0F,
    val bearingDegrees: Float? = null,
    val bearingAccuracyDegrees: Float = 0F,
    val verticalAccuracyMeters: Float = 0F
) {
    fun applyTo(location: Location) {
        location.time = timeMillis
        location.elapsedRealtimeNanos = elapsedRealtimeNanos
        location.latitude = latitude
        location.longitude = longitude
        accuracyMeters?.let { location.accuracy = it }
        location.altitude = altitudeMeters
        location.speed = speedMetersPerSecond
        location.speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond
        location.verticalAccuracyMeters = verticalAccuracyMeters
        if (bearingDegrees != null) {
            location.bearing = bearingDegrees
            location.bearingAccuracyDegrees = bearingAccuracyDegrees
        } else {
            location.removeBearing()
            location.removeBearingAccuracy()
        }
    }

    companion object {
        fun capture(
            latitude: Double,
            longitude: Double,
            accuracyMeters: Float?,
            wallClockMillis: () -> Long = { System.currentTimeMillis() },
            monotonicClockNanos: () -> Long = { SystemClock.elapsedRealtimeNanos() },
            speedMetersPerSecond: Float = 0F,
            speedAccuracyMetersPerSecond: Float = 0F,
            bearingDegrees: Float? = null,
            bearingAccuracyDegrees: Float = 0F,
            altitudeMeters: Double = 0.0,
            verticalAccuracyMeters: Float = 0F
        ) = SyntheticLocationMetadata(
            timeMillis = wallClockMillis(),
            elapsedRealtimeNanos = monotonicClockNanos(),
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters,
            altitudeMeters = altitudeMeters,
            speedMetersPerSecond = speedMetersPerSecond,
            speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond,
            bearingDegrees = bearingDegrees,
            bearingAccuracyDegrees = bearingAccuracyDegrees,
            verticalAccuracyMeters = verticalAccuracyMeters
        )
    }
}

internal object SyntheticLocationFactory {
    private val altitudeVariation = AltitudeVariation()

    fun create(
        provider: String,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float?,
        origin: Location? = null,
        copyOrigin: Boolean = false,
        speedMetersPerSecond: Float = 0F,
        speedAccuracyMetersPerSecond: Float = 0F,
        bearingDegrees: Float? = null,
        bearingAccuracyDegrees: Float = 0F,
        altitudeMeters: Double = 0.0,
        verticalAccuracyMeters: Float = 0F
    ): Location {
        val location = if (origin != null && copyOrigin) {
            Location(origin)
        } else {
            Location(origin?.provider ?: provider)
        }
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val effectiveAltitudeMeters = altitudeVariation.apply(
            baseAltitudeMeters = if (origin != null) origin.altitude else altitudeMeters,
            elapsedRealtimeNanos = nowNanos
        )
        val effectiveVerticalAccuracyMeters =
            if (origin != null && origin.hasVerticalAccuracy()) origin.verticalAccuracyMeters
            else verticalAccuracyMeters
        val effectiveAccuracyMeters = accuracyMeters
            ?: origin?.takeIf { it.hasAccuracy() }?.accuracy
        SyntheticLocationMetadata.capture(
            latitude,
            longitude,
            effectiveAccuracyMeters,
            speedMetersPerSecond = speedMetersPerSecond,
            speedAccuracyMetersPerSecond = speedAccuracyMetersPerSecond,
            bearingDegrees = bearingDegrees,
            bearingAccuracyDegrees = bearingAccuracyDegrees,
            altitudeMeters = effectiveAltitudeMeters,
            verticalAccuracyMeters = effectiveVerticalAccuracyMeters
        ).applyTo(location)
        if (origin?.hasBearing() == true) {
            location.bearing = origin.bearing
            if (origin.hasBearingAccuracy()) {
                location.bearingAccuracyDegrees = origin.bearingAccuracyDegrees
            } else {
                location.removeBearingAccuracy()
            }
        }
        try {
            // Location.setIsFromMockProvider is a hidden Android API. Clear the mock marker,
            // especially when this Location was copied from an origin that already had it set.
            // This changes only the framework flag; it does not make the synthetic coordinates real.
            HiddenApiBypass.invoke(location.javaClass, location, "setIsFromMockProvider", false)
        } catch (exception: Throwable) {
            // Keep returning the synthetic location if this Android version blocks or changes the API.
            // In that case the mock marker may remain unchanged.
            XposedBridge.log("LocationHook: unable to set mock $exception")
        }
        return location
    }
}
