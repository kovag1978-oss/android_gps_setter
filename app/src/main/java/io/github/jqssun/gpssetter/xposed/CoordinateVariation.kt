package io.github.jqssun.gpssetter.xposed

import java.util.Random
import kotlin.math.abs
import kotlin.math.cos

internal data class VariedCoordinates(
    val latitude: Double,
    val longitude: Double
)

internal class CoordinateVariation(
    private val random: Random = Random(),
    private val maximumOffsetMeters: Double = 0.2,
    private val minimumSegmentNanos: Long = 3_000_000_000L,
    private val segmentVariationNanos: Long = 5_000_000_000L
) {
    private data class AxisState(
        var startMeters: Double = 0.0,
        var targetMeters: Double = 0.0,
        var startNanos: Long = 0L,
        var durationNanos: Long = 0L,
        var initialized: Boolean = false
    )

    private val north = AxisState()
    private val east = AxisState()

    @Synchronized
    fun apply(latitude: Double, longitude: Double, elapsedRealtimeNanos: Long): VariedCoordinates {
        val northMeters = nextOffset(north, elapsedRealtimeNanos)
        val eastMeters = nextOffset(east, elapsedRealtimeNanos)
        val metersPerDegreeLatitude = 111_320.0
        val metersPerDegreeLongitude =
            metersPerDegreeLatitude * cos(Math.toRadians(latitude))
        val variedLatitude = (latitude + northMeters / metersPerDegreeLatitude).coerceIn(-90.0, 90.0)
        val variedLongitude = if (abs(metersPerDegreeLongitude) < 1e-6) {
            longitude
        } else {
            val longitudeOffset = eastMeters / metersPerDegreeLongitude
            ((longitude + longitudeOffset + 540.0) % 360.0) - 180.0
        }
        return VariedCoordinates(variedLatitude, variedLongitude)
    }

    private fun nextOffset(axis: AxisState, nowNanos: Long): Double {
        if (!axis.initialized) {
            axis.startNanos = nowNanos
            axis.durationNanos = nextDuration()
            axis.targetMeters = nextTarget()
            axis.initialized = true
            return axis.startMeters
        }

        if (nowNanos < axis.startNanos) return axis.startMeters
        if (nowNanos - axis.startNanos >= axis.durationNanos) {
            axis.startMeters = axis.targetMeters
            axis.targetMeters = nextTarget()
            axis.startNanos = nowNanos
            axis.durationNanos = nextDuration()
            return axis.startMeters
        }

        val progress = (nowNanos - axis.startNanos).toDouble() / axis.durationNanos
        val easedProgress = progress * progress * (3.0 - 2.0 * progress)
        return axis.startMeters + (axis.targetMeters - axis.startMeters) * easedProgress
    }

    private fun nextTarget(): Double =
        (random.nextDouble() * 2.0 - 1.0) * maximumOffsetMeters

    private fun nextDuration(): Long =
        minimumSegmentNanos + (random.nextDouble() * segmentVariationNanos).toLong()
}
