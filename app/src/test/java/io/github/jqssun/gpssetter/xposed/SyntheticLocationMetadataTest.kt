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
}
