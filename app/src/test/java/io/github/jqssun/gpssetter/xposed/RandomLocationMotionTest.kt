package io.github.jqssun.gpssetter.xposed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.cos
import kotlin.math.hypot

class RandomLocationMotionTest {
    @Test
    fun keepsChangingDirectionDuringOneMinuteOfUpdates() {
        val motion = RandomLocationMotion(Random(99))
        var previousBearing: Float? = null
        var headingChanges = 0

        repeat(301) { index ->
            val sample = motion.next(
                latitude = 37.4219999,
                longitude = -122.0840575,
                radiusMeters = 50.0,
                nowNanos = index * 200_000_000L
            )
            sample.bearingDegrees?.let { bearing ->
                previousBearing?.let { previous ->
                    if (kotlin.math.abs(((bearing - previous + 540F) % 360F) - 180F) > 5F) {
                        headingChanges++
                    }
                }
                previousBearing = bearing
            }
        }

        assertTrue("Heading should keep changing instead of settling on a long leg", headingChanges > 10)
    }

    @Test
    fun keepsMovingAndChangesHeadingWithinConfiguredRadius() {
        val motion = RandomLocationMotion(Random(42))
        val centerLatitude = 37.4219999
        val centerLongitude = -122.0840575
        val radiusMeters = 50.0
        var previousBearing: Float? = null
        var headingChanges = 0
        var movedSamples = 0

        repeat(1_000) { index ->
            val sample = motion.next(
                latitude = centerLatitude,
                longitude = centerLongitude,
                radiusMeters = radiusMeters,
                nowNanos = index * 1_000_000_000L
            )
            val northMeters = (sample.latitude - centerLatitude) * 111_320.0
            val eastMeters = (sample.longitude - centerLongitude) *
                111_320.0 * cos(Math.toRadians(centerLatitude))
            assertTrue(hypot(eastMeters, northMeters) <= radiusMeters + 0.01)

            if (sample.speedMetersPerSecond > 0F) movedSamples++
            sample.bearingDegrees?.let { bearing ->
                previousBearing?.let { previous ->
                    if (kotlin.math.abs(((bearing - previous + 540F) % 360F) - 180F) > 5F) {
                        headingChanges++
                    }
                }
                previousBearing = bearing
            }
        }

        assertTrue("The random path should keep moving", movedSamples > 500)
        assertTrue("The random path should continue changing direction", headingChanges > 4)
    }

    @Test
    fun intermittentlyOmitsBearingWithoutStoppingMovement() {
        val motion = RandomLocationMotion(Random(123))
        var samplesWithBearing = 0
        var movingSamplesWithoutBearing = 0

        repeat(1_001) { index ->
            val sample = motion.next(
                latitude = 37.4219999,
                longitude = -122.0840575,
                radiusMeters = 20.0,
                nowNanos = index * 1_000_000_000L
            )
            if (sample.bearingDegrees != null) {
                samplesWithBearing++
            } else if (sample.speedMetersPerSecond > 0F) {
                movingSamplesWithoutBearing++
            }
        }

        assertTrue("Bearing should be present for some updates", samplesWithBearing > 0)
        assertTrue("Bearing should be omitted for some updates", samplesWithBearing < 1_001)
        assertTrue(
            "Movement should continue while bearing is omitted",
            movingSamplesWithoutBearing > 0
        )
    }

    @Test
    fun resetsToNewCenterWithoutReusingOldHeading() {
        val motion = RandomLocationMotion(Random(7))
        motion.next(10.0, 20.0, 20.0, 1_000_000_000L)
        val sample = motion.next(10.0, 20.0, 20.0, 2_000_000_000L)
        assertNotNull(sample.bearingDegrees)

        val resetSample = motion.next(11.0, 21.0, 20.0, 3_000_000_000L)

        assertEquals(11.0, resetSample.latitude, 0.0)
        assertEquals(21.0, resetSample.longitude, 0.0)
        assertEquals(0F, resetSample.speedMetersPerSecond)
        assertEquals(null, resetSample.bearingDegrees)
    }

    @Test
    fun supportsRadiusAsSmallAsTenCentimeters() {
        val motion = RandomLocationMotion(Random(11))
        val centerLatitude = 48.8584
        val centerLongitude = 2.2945

        repeat(100) { index ->
            val sample = motion.next(
                latitude = centerLatitude,
                longitude = centerLongitude,
                radiusMeters = 0.1,
                nowNanos = index * 1_000_000_000L
            )
            val northMeters = (sample.latitude - centerLatitude) * 111_320.0
            val eastMeters = (sample.longitude - centerLongitude) *
                111_320.0 * cos(Math.toRadians(centerLatitude))
            assertTrue(hypot(eastMeters, northMeters) <= 0.1 + 0.001)
        }
    }
}
