package io.github.jqssun.gpssetter.xposed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

class AccuracyVariationTest {
    @Test
    fun parsesRangeAndSupportsPreviouslySavedSingleValue() {
        assertEquals(AccuracyRange(1F, 15F), AccuracyRange.parse("1-15"))
        assertEquals(AccuracyRange(2.5F, 15F), AccuracyRange.parse("2,5–15"))
        assertEquals(AccuracyRange(1F, 10F), AccuracyRange.parse("10"))
        assertNull(AccuracyRange.parse("15-1"))
        assertNull(AccuracyRange.parse("0-15"))
        assertNull(AccuracyRange.parse("1-101"))
        assertNull(AccuracyRange.parse("1-"))
    }

    @Test
    fun accuracyChangesSmoothlyAndStaysInsideConfiguredRange() {
        val variation = AccuracyVariation(Random(23))
        val range = AccuracyRange(1F, 15F)
        val samples = (0..180).map { second ->
            variation.next(range, second * 1_000_000_000L)
        }

        assertEquals(8F, samples.first(), 0F)
        assertTrue(samples.all { it in range.minimumMeters..range.maximumMeters })
        assertTrue("Accuracy should vary over time", samples.distinct().size > 10)
        assertTrue(
            "Accuracy should move gradually rather than jump on each fix",
            samples.zipWithNext().all { (first, second) -> kotlin.math.abs(second - first) < 1F }
        )
    }

    @Test
    fun equalRangeProducesFixedAccuracy() {
        val variation = AccuracyVariation(Random(3))
        val range = AccuracyRange(7F, 7F)

        assertEquals(7F, variation.next(range, 0L), 0F)
        assertEquals(7F, variation.next(range, 60_000_000_000L), 0F)
    }
}
