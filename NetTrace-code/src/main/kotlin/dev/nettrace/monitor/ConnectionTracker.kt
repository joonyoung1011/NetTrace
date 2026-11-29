package dev.nettrace.monitor

import dev.nettrace.network.PingResult

/**
 * Tracks connection state across consecutive measurements
 * to distinguish new failures, ongoing outages, and recovery.
 */
class ConnectionTracker(
    private val spikeThresholdMs: Double = 100.0
) {

    private var outageStartedAt: Long? = null

    init {
        require(spikeThresholdMs.isFinite() && spikeThresholdMs > 0) {
            "Latency threshold must be positive and finite"
        }
    }

    fun evaluate(target: String, result: PingResult): NetworkMeasurement {

        val outageStart = outageStartedAt
        val timestamp = result.timestampMill

        if (!result.reachable) {
            if (outageStart == null) {
                // Preserve the first failed measurement to estimate the duration of consecutive probe failures.
                outageStartedAt = timestamp

                return NetworkMeasurement(target, result, NetworkEvent.CONNECTION_LOST, 0L)
            }

            return NetworkMeasurement(target, result, NetworkEvent.CONNECTION_DOWN, (timestamp - outageStart).coerceAtLeast(0L))
        }

        if (outageStart != null) {
            outageStartedAt = null

            // Prioritize recovery over latency spikes so that the end of an outage is always recorded.
            return NetworkMeasurement(target, result, NetworkEvent.CONNECTION_RESTORED, (timestamp - outageStart).coerceAtLeast(0L))
        }

        val event = if (result.latencyMs != null && result.latencyMs >= spikeThresholdMs) {
            NetworkEvent.LATENCY_SPIKE
        } else {
            NetworkEvent.NORMAL
        }

        return NetworkMeasurement(target, result, event)
    }
}