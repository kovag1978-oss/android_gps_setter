package io.github.jqssun.gpssetter.xposed

import java.util.Random
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal data class RandomLocationMotionSample(
    val latitude: Double,
    val longitude: Double,
    val speedMetersPerSecond: Float,
    val bearingDegrees: Float?
)

internal class RandomLocationMotion(
    private val random: Random = Random()
) {
    private var centerLatitude: Double? = null
    private var centerLongitude: Double? = null
    private var radiusMeters: Double = 0.0
    private var eastMeters = 0.0
    private var northMeters = 0.0
    private var targetEastMeters = 0.0
    private var targetNorthMeters = 0.0
    private var lastUpdateNanos: Long? = null
    private var speedMetersPerSecond = 1.0
    private var bearingDegrees: Float? = null
    private var bearingAvailable = false
    private var nextBearingAvailabilityChangeNanos = 0L

    @Synchronized
    fun next(
        latitude: Double,
        longitude: Double,
        radiusMeters: Double,
        nowNanos: Long
    ): RandomLocationMotionSample {
        val radius = radiusMeters.coerceAtLeast(0.1)
        if (centerLatitude != latitude || centerLongitude != longitude || this.radiusMeters != radius) {
            reset(latitude, longitude, radius, nowNanos)
            return sample()
        }

        updateBearingAvailability(nowNanos)
        val previousUpdate = lastUpdateNanos
        lastUpdateNanos = nowNanos
        if (previousUpdate != null && nowNanos > previousUpdate) {
            move((nowNanos - previousUpdate) / 1_000_000_000.0)
        }
        return sample()
    }

    @Synchronized
    fun reset() {
        centerLatitude = null
        centerLongitude = null
        lastUpdateNanos = null
        bearingDegrees = null
        bearingAvailable = false
        nextBearingAvailabilityChangeNanos = 0L
    }

    private fun reset(latitude: Double, longitude: Double, radius: Double, nowNanos: Long) {
        centerLatitude = latitude
        centerLongitude = longitude
        radiusMeters = radius
        eastMeters = 0.0
        northMeters = 0.0
        lastUpdateNanos = nowNanos
        bearingDegrees = null
        updateBearingAvailability(nowNanos, initialize = true)
        chooseTarget()
    }

    private fun updateBearingAvailability(nowNanos: Long, initialize: Boolean = false) {
        if (initialize || nowNanos >= nextBearingAvailabilityChangeNanos) {
            bearingAvailable = random.nextBoolean()
            val durationSeconds = if (bearingAvailable) {
                8 + random.nextInt(13)
            } else {
                2 + random.nextInt(5)
            }
            nextBearingAvailabilityChangeNanos = nowNanos + durationSeconds * 1_000_000_000L
        }
    }

    private fun move(elapsedSeconds: Double) {
        var remainingMeters = speedMetersPerSecond * elapsedSeconds.coerceIn(0.0, 5.0)
        var targetChanges = 0

        while (remainingMeters > 0.0 && targetChanges < 64) {
            val deltaEast = targetEastMeters - eastMeters
            val deltaNorth = targetNorthMeters - northMeters
            val distanceToTarget = hypot(deltaEast, deltaNorth)
            if (distanceToTarget <= 0.01) {
                chooseTarget()
                targetChanges++
                continue
            }

            val bearingRadians = atan2(deltaEast, deltaNorth)
            bearingDegrees = ((Math.toDegrees(bearingRadians) + 360.0) % 360.0).toFloat()
            val stepMeters = min(remainingMeters, distanceToTarget)
            if (stepMeters >= distanceToTarget) {
                eastMeters = targetEastMeters
                northMeters = targetNorthMeters
                remainingMeters -= distanceToTarget
                chooseTarget()
                targetChanges++
            } else {
                eastMeters += sin(bearingRadians) * stepMeters
                northMeters += cos(bearingRadians) * stepMeters
                remainingMeters = 0.0
            }
        }
    }

    private fun chooseTarget() {
        val maxLegMeters = min(4.0, radiusMeters * 0.35)
        val distance = maxLegMeters * (0.5 + random.nextDouble() * 0.5)
        val angle = random.nextDouble() * 2.0 * Math.PI
        val candidateEast = eastMeters + distance * sin(angle)
        val candidateNorth = northMeters + distance * cos(angle)
        val targetRadius = radiusMeters * 0.98
        val candidateRadius = hypot(candidateEast, candidateNorth)
        val scale = if (candidateRadius > targetRadius) targetRadius / candidateRadius else 1.0
        targetEastMeters = candidateEast * scale
        targetNorthMeters = candidateNorth * scale
        speedMetersPerSecond = 1.2 + random.nextDouble() * 0.8
    }

    private fun sample(): RandomLocationMotionSample {
        val latitude = requireNotNull(centerLatitude)
        val longitude = requireNotNull(centerLongitude)
        val metersPerDegreeLatitude = 111_320.0
        val metersPerDegreeLongitude = metersPerDegreeLatitude *
            max(0.01, cos(Math.toRadians(latitude)))
        return RandomLocationMotionSample(
            latitude = latitude + northMeters / metersPerDegreeLatitude,
            longitude = longitude + eastMeters / metersPerDegreeLongitude,
            speedMetersPerSecond = if (bearingDegrees == null) 0F else speedMetersPerSecond.toFloat(),
            bearingDegrees = if (bearingAvailable) bearingDegrees else null
        )
    }
}
