package dev.nettrace.benchmark

import java.util.Locale

object BenchmarkPrinter {

    fun print(results: List<BenchmarkResult>) {
        println("\n========== Benchmark Results ==========")

        results.forEach { result ->
            println("\n[${result.target}] ${result.host}")
            println("---------------------------------------")

            println("Total Samples     : ${result.totalSamples}")
            println("Successful        : ${result.successfulSamples}")
            println("Failed            : ${result.failedSamples}")

            println(
                "Failure Rate      : " +
                        "${format(result.failureRate)}%"
            )

            println(
                "Average Latency   : " +
                        formatLatency(result.averageLatencyMs)
            )

            println(
                "Minimum Latency   : " +
                        formatLatency(result.minimumLatencyMs)
            )

            println(
                "Maximum Latency   : " +
                        formatLatency(result.maximumLatencyMs)
            )

            println(
                "Jitter            : " +
                        formatLatency(result.jitterMs)
            )

            println(
                "P95 Latency       : " +
                        formatLatency(result.p95LatencyMs)
            )

            println(
                "P99 Latency       : " +
                        formatLatency(result.p99LatencyMs)
            )

            println("Latency Spikes    : ${result.latencySpikeCount}")
            println("Outages           : ${result.outageCount}")

            println(
                "Longest Outage    : " +
                        "${format(result.longestOutageMs / 1000.0)} s"
            )

            println(
                "Sample Duration   : " +
                        "${format(result.durationMs / 1000.0)} s"
            )
        }
    }

    fun format(value: Double?): String {
        return value?.let {
            String.format(Locale.US, "%.2f", it)
        } ?: "N/A"
    }

    fun formatLatency(value: Double?): String {
        return value?.let {
            "${format(it)} ms"
        } ?: "N/A"
    }
}