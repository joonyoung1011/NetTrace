package dev.nettrace.benchmark

data class BenchmarkResult(
    val target: String,
    val host: String,
    val totalSamples: Int,
    val successfulSamples: Int,
    val failedSamples: Int,
    val failureRate: Double,
    val averageLatencyMs: Double?,
    val minimumLatencyMs: Double?,
    val maximumLatencyMs: Double?,
    val jitterMs: Double?,
    val p95LatencyMs: Double?,
    val p99LatencyMs: Double?,
    val latencySpikeCount: Int,
    val outageCount: Int,
    val longestOutageMs: Long,
    val durationMs: Long
)