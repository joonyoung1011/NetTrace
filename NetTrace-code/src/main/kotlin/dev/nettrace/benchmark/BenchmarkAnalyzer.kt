package dev.nettrace.benchmark

import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import kotlin.math.abs
import kotlin.math.ceil

/**
 * Calculates network statistics independently of live monitoring.
 */
class BenchmarkAnalyzer {

    fun analyze(
        measurements: List<NetworkMeasurement>
    ): List<BenchmarkResult> {

        require(measurements.isNotEmpty()) {
            "No measurements available"
        }

        // Keep gateway and external measurements separate
        // because they represent different network paths.
        return measurements
            .groupBy { it.target to it.result.host }
            .map { (key, samples) ->
                analyzeTarget(key.first, key.second, samples)
            }
    }

    private fun analyzeTarget(
        target: String,
        host: String,
        measurements: List<NetworkMeasurement>
    ): BenchmarkResult {

        val ordered = measurements.sortedBy {
            it.result.timestampMill
        }

        val successful = ordered.filter {
            it.result.reachable
        }

        val latencies = successful.mapNotNull {
            it.result.latencyMs
        }

        val failed = ordered.size - successful.size

        val failureRate =
            failed.toDouble() / ordered.size * 100.0

        val duration =
            ordered.last().result.timestampMill - ordered.first().result.timestampMill

        return BenchmarkResult(
            target = target,
            host = host,
            totalSamples = ordered.size,
            successfulSamples = successful.size,
            failedSamples = failed,
            failureRate = failureRate,

            averageLatencyMs = if (latencies.isEmpty()) {
                null
            } else {
                latencies.average()
            },

            minimumLatencyMs = latencies.minOrNull(),
            maximumLatencyMs = latencies.maxOrNull(),
            jitterMs = calculateJitter(ordered),
            p95LatencyMs = percentile(latencies, 0.95),
            p99LatencyMs = percentile(latencies, 0.99),

            latencySpikeCount = ordered.count {
                it.event == NetworkEvent.LATENCY_SPIKE
            },

            outageCount = ordered.count {
                it.event == NetworkEvent.CONNECTION_LOST
            },

            longestOutageMs = ordered
                .mapNotNull { it.outageDurationMs }
                .maxOrNull() ?: 0L,

            durationMs = duration
        )
    }

    internal fun calculateJitter(
        measurements: List<NetworkMeasurement>
    ): Double? {

        // Exclude pairs separated by failed probes because
        // they do not represent consecutive latency observations.
        /*
            J=\frac{\sum_{i=2}^{n}|L_i-L_{i-1}|}{n-1} (LaTeX)
            Mean Absolute Difference standard Jitter Formula
         */
        val differences = measurements
            .zipWithNext()
            .mapNotNull { (previous, current) ->

                val first = previous.result.latencyMs
                val second = current.result.latencyMs

                if (
                    previous.result.reachable &&
                    current.result.reachable &&
                    first != null &&
                    second != null
                ) {
                    abs(second - first)
                } else {
                    null
                }
            }

        return if (differences.isEmpty()) {
            null
        } else {
            differences.average()
        }
    }

    internal fun percentile(
        values: List<Double>,
        percentile: Double
    ): Double? {

        require(percentile > 0 && percentile <= 1)

        if (values.isEmpty()) {
            return null
        }

        val sorted = values.sorted()

        // Use the nearest-rank method so percentiles
        // correspond to actual observed latency values.
        val index = ceil(percentile * sorted.size).toInt() - 1

        return sorted[index]
    }
}


