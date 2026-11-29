package dev.nettrace.benchmark

import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.network.PingResult
import kotlin.test.*

class BenchmarkAnalyzerTest {

    private val analyzer = BenchmarkAnalyzer()

    private fun sample(
        latency: Double?,
        timestamp: Long,
        target: String = "EXTERNAL",
        event: NetworkEvent = NetworkEvent.NORMAL
    ): NetworkMeasurement {

        return NetworkMeasurement(
            target = target,
            result = PingResult(
                host = "1.1.1.1",
                reachable = latency != null,
                latencyMs = latency,
                timestampMill = timestamp
            ),
            event = event
        )
    }

    @Test
    fun calculatesLatencyStatistics() {
        val result = analyzer.analyze(
            listOf(
                sample(10.0, 1000),
                sample(20.0, 2000),
                sample(30.0, 3000)
            )
        ).single()

        assertEquals(20.0, result.averageLatencyMs)
        assertEquals(10.0, result.minimumLatencyMs)
        assertEquals(30.0, result.maximumLatencyMs)
        assertEquals(10.0, result.jitterMs)
        assertEquals(30.0, result.p95LatencyMs)
    }

    @Test
    fun calculatesFailureRate() {
        val result = analyzer.analyze(
            listOf(
                sample(10.0, 1000),
                sample(null, 2000),
                sample(20.0, 3000),
                sample(30.0, 4000)
            )
        ).single()

        assertEquals(4, result.totalSamples)
        assertEquals(3, result.successfulSamples)
        assertEquals(1, result.failedSamples)
        assertEquals(25.0, result.failureRate)
    }

    @Test
    fun handlesAllFailedSamples() {
        val result = analyzer.analyze(
            listOf(
                sample(null, 1000),
                sample(null, 2000)
            )
        ).single()

        assertEquals(100.0, result.failureRate)
        assertNull(result.averageLatencyMs)
        assertNull(result.jitterMs)
        assertNull(result.p95LatencyMs)
    }

    @Test
    fun excludesFailedPairsFromJitter() {
        val result = analyzer.analyze(
            listOf(
                sample(10.0, 1000),
                sample(null, 2000),
                sample(50.0, 3000),
                sample(60.0, 4000)
            )
        ).single()

        assertEquals(10.0, result.jitterMs)
    }

    @Test
    fun separatesTargets() {
        val results = analyzer.analyze(
            listOf(
                sample(10.0, 1000, "GATEWAY"),
                sample(20.0, 1000, "EXTERNAL")
            )
        )

        assertEquals(2, results.size)
    }

    @Test
    fun calculatesPercentile() {
        val values = (1..100).map { it.toDouble() }

        assertEquals(95.0, analyzer.percentile(values, 0.95))
        assertEquals(99.0, analyzer.percentile(values, 0.99))
    }

    @Test
    fun rejectsEmptyMeasurements() {
        assertFailsWith<IllegalArgumentException> {
            analyzer.analyze(emptyList())
        }
    }
}