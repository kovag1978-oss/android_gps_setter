package io.github.jqssun.gpssetter.xposed

import java.util.Random

internal data class AccuracyRange(
    val minimumMeters: Float,
    val maximumMeters: Float
) {
    companion object {
        const val MIN_ALLOWED_METERS = 1F
        const val MAX_ALLOWED_METERS = 100F
        const val DEFAULT_VALUE = "1-15"
        val DEFAULT = AccuracyRange(1F, 15F)

        fun parse(value: String?): AccuracyRange? {
            val normalized = value?.trim()?.replace(',', '.') ?: return null
            val parts = normalized.split(Regex("\\s*[-–]\\s*"))
            val minimum: Float
            val maximum: Float
            when (parts.size) {
                1 -> {
                    minimum = MIN_ALLOWED_METERS
                    maximum = parts[0].toFloatOrNull() ?: return null
                }
                2 -> {
                    minimum = parts[0].toFloatOrNull() ?: return null
                    maximum = parts[1].toFloatOrNull() ?: return null
                }
                else -> return null
            }
            if (!minimum.isFinite() || !maximum.isFinite() ||
                minimum < MIN_ALLOWED_METERS ||
                maximum > MAX_ALLOWED_METERS ||
                minimum > maximum
            ) return null
            return AccuracyRange(minimum, maximum)
        }
    }
}

internal class AccuracyVariation(
    private val random: Random = Random()
) {
    private var activeRange: AccuracyRange? = null
    private var segmentStartMeters = 0F
    private var targetMeters = 0F
    private var segmentStartNanos = 0L
    private var segmentDurationNanos = 0L

    @Synchronized
    fun next(range: AccuracyRange, nowNanos: Long): Float {
        if (range.minimumMeters == range.maximumMeters) {
            activeRange = range
            segmentStartMeters = range.minimumMeters
            targetMeters = range.minimumMeters
            segmentStartNanos = nowNanos
            segmentDurationNanos = 0L
            return range.minimumMeters
        }

        if (activeRange != range) {
            activeRange = range
            segmentStartMeters = (range.minimumMeters + range.maximumMeters) / 2F
            beginNextSegment(nowNanos, range)
            return segmentStartMeters
        }

        val progress = ((nowNanos - segmentStartNanos).toDouble() / segmentDurationNanos)
            .coerceIn(0.0, 1.0)
        if (progress >= 1.0) {
            segmentStartMeters = targetMeters
            beginNextSegment(nowNanos, range)
            return segmentStartMeters
        }

        val easedProgress = progress * progress * (3.0 - 2.0 * progress)
        return (segmentStartMeters + (targetMeters - segmentStartMeters) * easedProgress)
            .toFloat()
            .coerceIn(range.minimumMeters, range.maximumMeters)
    }

    private fun beginNextSegment(nowNanos: Long, range: AccuracyRange) {
        segmentStartNanos = nowNanos
        segmentDurationNanos = (22L + random.nextInt(19)) * 1_000_000_000L
        targetMeters = (range.minimumMeters +
            random.nextFloat() * (range.maximumMeters - range.minimumMeters)
        ).coerceIn(range.minimumMeters, range.maximumMeters)
    }
}
