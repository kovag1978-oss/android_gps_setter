package io.github.jqssun.gpssetter.xposed

import org.junit.Assert.assertEquals
import org.junit.Test

class SyntheticLocationMetadataTest {
    @Test
    fun captureUsesCurrentTimesAndConsistentLocationFields() {
        val metadata = SyntheticLocationMetadata.capture(
            latitude = 51.5072,
            longitude = -0.1276,
            accuracyMeters = 12f,
            wallClockMillis = { 1_234_567L },
            monotonicClockNanos = { 9_876_543_210L }
        )

        assertEquals(1_234_567L, metadata.timeMillis)
        assertEquals(9_876_543_210L, metadata.elapsedRealtimeNanos)
        assertEquals(51.5072, metadata.latitude, 0.0)
        assertEquals(-0.1276, metadata.longitude, 0.0)
        assertEquals(12f, metadata.accuracyMeters)
        assertEquals(0.0, metadata.altitudeMeters, 0.0)
        assertEquals(0f, metadata.speedMetersPerSecond)
        assertEquals(0f, metadata.speedAccuracyMetersPerSecond)
        assertEquals(null, metadata.bearingDegrees)
        assertEquals(0f, metadata.bearingAccuracyDegrees)
        assertEquals(0f, metadata.verticalAccuracyMeters)
    }

    @Test
    fun captureReadsEachClockForEveryLocation() {
        var wallClockReads = 0
        var monotonicClockReads = 0

        repeat(2) {
            SyntheticLocationMetadata.capture(
                latitude = 0.0,
                longitude = 0.0,
                accuracyMeters = 10f,
                wallClockMillis = {
                    wallClockReads++
                    wallClockReads.toLong()
                },
                monotonicClockNanos = {
                    monotonicClockReads++
                    monotonicClockReads.toLong()
                }
            )
        }

        assertEquals(2, wallClockReads)
        assertEquals(2, monotonicClockReads)
    }

    @Test
    fun captureIncludesMotionAndAccuracyFields() {
        val metadata = SyntheticLocationMetadata.capture(
            latitude = 40.7128,
            longitude = -74.0060,
            accuracyMeters = 8f,
            wallClockMillis = { 1_234_567L },
            monotonicClockNanos = { 9_876_543_210L },
            speedMetersPerSecond = 12.5f,
            speedAccuracyMetersPerSecond = 1.2f,
            bearingDegrees = 245f,
            bearingAccuracyDegrees = 10f,
            altitudeMeters = 30.0,
            verticalAccuracyMeters = 4f
        )

        assertEquals(12.5f, metadata.speedMetersPerSecond)
        assertEquals(1.2f, metadata.speedAccuracyMetersPerSecond)
        assertEquals(245f, metadata.bearingDegrees)
        assertEquals(10f, metadata.bearingAccuracyDegrees)
        assertEquals(30.0, metadata.altitudeMeters, 0.0)
        assertEquals(4f, metadata.verticalAccuracyMeters)
    }
}
