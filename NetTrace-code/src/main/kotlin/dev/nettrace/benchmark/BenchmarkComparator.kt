package dev.nettrace.benchmark

class BenchmarkComparator {

    fun compare(
        first: BenchmarkResult,
        second: BenchmarkResult
    ): List<MetricComparison> {

        require(first.target == second.target) {
            "Cannot compare different target types"
        }

        require(first.host == second.host) {
            "Measurements must use the same external host"
        }

        return listOf(
            compareMetric(
                "Average Latency",
                first.averageLatencyMs,
                second.averageLatencyMs,
                "ms"
            ),
            compareMetric(
                "Jitter",
                first.jitterMs,
                second.jitterMs,
                "ms"
            ),
            compareMetric(
                "P95 Latency",
                first.p95LatencyMs,
                second.p95LatencyMs,
                "ms"
            ),
            compareMetric(
                "P99 Latency",
                first.p99LatencyMs,
                second.p99LatencyMs,
                "ms"
            ),
            compareMetric(
                "Failure Rate",
                first.failureRate,
                second.failureRate,
                "%"
            )
        )
    }

    internal fun compareMetric(
        name: String,
        first: Double?,
        second: Double?,
        unit: String
    ): MetricComparison {

        // Avoid ranking unavailable measurements as zero,
        // which would incorrectly favor failed benchmarks.
        val winner = when {
            first == null || second == null -> "N/A"
            first < second -> "A"
            second < first -> "B"
            else -> "TIE"
        }

        return MetricComparison(
            name,
            first,
            second,
            unit,
            winner
        )
    }
}

data class MetricComparison(
    val metric: String,
    val first: Double?,
    val second: Double?,
    val unit: String,
    val winner: String
)