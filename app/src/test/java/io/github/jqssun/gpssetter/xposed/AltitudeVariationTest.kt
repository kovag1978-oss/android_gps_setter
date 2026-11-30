package io.github.jqssun.gpssetter.xposed

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AltitudeVariationTest {
    @Test
    fun altitudeVariesSmoothlyWithinSmallBoundsWithoutCumulativeDrift() {
        val variation = AltitudeVariation()
        var reportedAltitude = 120.0
        var minimumAltitude = reportedAltitude
        var maximumAltitude = reportedAltitude
        var previousAltitude = reportedAltitude

        repeat(600) { index ->
            reportedAltitude = variation.apply(
                baseAltitudeMeters = reportedAltitude,
                elapsedRealtimeNanos = index * 1_000_000_000L
            )
            minimumAltitude = minOf(minimumAltitude, reportedAltitude)
            maximumAltitude = maxOf(maximumAltitude, reportedAltitude)
            assertTrue(
                "Altitude should vary smoothly",
                abs(reportedAltitude - previousAltitude) < 0.2
            )
            previousAltitude = reportedAltitude
        }

        assertTrue("Altitude variation should stay under 0.61 m", maximumAltitude - minimumAltitude <= 1.21)
        assertTrue("Altitude should not drift away from its base", abs(reportedAltitude - 120.0) < 0.61)
    }

    @Test
    fun variationPreservesBaseAltitude() {
        val variation = AltitudeVariation(
            firstPhaseRadians = 0.0,
            secondPhaseRadians = 0.0
        )

        val altitude = variation.apply(450.0, 0L)

        assertTrue(abs(altitude - 450.0) < 0.0001)
    }
}
