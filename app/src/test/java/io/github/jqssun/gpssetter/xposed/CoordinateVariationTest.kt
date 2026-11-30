package io.github.jqssun.gpssetter.xposed

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

class CoordinateVariationTest {
    @Test
    fun latitudeAndLongitudeStayWithinTwoDecimetersAndDoNotRepeatPeriodically() {
        val variation = CoordinateVariation(random = java.util.Random(42))
        val baseLatitude = 37.4219999
        val baseLongitude = -122.0840575
        var latitudeOffsetRange = 0.0
        var longitudeOffsetRange = 0.0
        var previous = variation.apply(baseLatitude, baseLongitude, 0L)
        val samples = mutableListOf<VariedCoordinates>()

        repeat(601) { index ->
            val coordinates = variation.apply(
                baseLatitude,
                baseLongitude,
                index * 200_000_000L
            )
            samples += coordinates
            val northMeters = (coordinates.latitude - baseLatitude) * 111_320.0
            val eastMeters = (coordinates.longitude - baseLongitude) *
                111_320.0 * cos(Math.toRadians(baseLatitude))
            latitudeOffsetRange = maxOf(latitudeOffsetRange, abs(northMeters))
            longitudeOffsetRange = maxOf(longitudeOffsetRange, abs(eastMeters))

            assertTrue(abs(northMeters) <= 0.200001)
            assertTrue(abs(eastMeters) <= 0.200001)
            val previousNorthMeters = (previous.latitude - baseLatitude) * 111_320.0
            val previousEastMeters = (previous.longitude - baseLongitude) *
                111_320.0 * cos(Math.toRadians(baseLatitude))
            assertTrue(
                "Coordinate changes should remain gradual",
                hypot(northMeters - previousNorthMeters, eastMeters - previousEastMeters) < 0.05
            )
            previous = coordinates
        }

        assertTrue("Latitude should fluctuate", latitudeOffsetRange > 0.05)
        assertTrue("Longitude should fluctuate", longitudeOffsetRange > 0.05)
        assertTrue(
            "Random target sequence should not repeat after a fixed period",
            samples.subList(0, 100) != samples.subList(200, 300)
        )
    }

    @Test
    fun longitudeVariationWrapsAcrossTheDateLine() {
        val coordinates = CoordinateVariation(random = java.util.Random(7))
            .apply(0.0, 180.0, 0L)

        assertTrue(coordinates.longitude in -180.0..180.0)
    }
}
