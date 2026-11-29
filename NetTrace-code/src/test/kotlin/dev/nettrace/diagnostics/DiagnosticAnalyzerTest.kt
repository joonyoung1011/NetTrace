package dev.nettrace.diagnostics

import dev.nettrace.benchmark.BenchmarkResult
import kotlin.test.*

class DiagnosticAnalyzerTest {

    private val analyzer = DiagnosticAnalyzer()

    private fun benchmark(
        target: String,
        failureRate: Double = 0.0,
        p95: Double = 20.0,
        jitter: Double = 2.0
    ): BenchmarkResult {

        val failed = failureRate.toInt()

        return BenchmarkResult(
            target = target,
            host = if (target == "GATEWAY") {
                "192.168.1.1"
            } else {
                "1.1.1.1"
            },
            totalSamples = 100,
            successfulSamples = 100 - failed,
            failedSamples = failed,
            failureRate = failureRate,
            averageLatencyMs = 15.0,
            minimumLatencyMs = 10.0,
            maximumLatencyMs = p95,
            jitterMs = jitter,
            p95LatencyMs = p95,
            p99LatencyMs = p95,
            latencySpikeCount = 0,
            outageCount = 0,
            longestOutageMs = 0,
            durationMs = 99000
        )
    }

    @Test
    fun stableNetwork() {
        val findings = analyzer.analyze(
            listOf(
                benchmark("GATEWAY"),
                benchmark("EXTERNAL")
            )
        )

        assertEquals(1, findings.size)
        assertEquals(Severity.INFO, findings.single().severity)
    }

    @Test
    fun detectsHighFailureRate() {
        val findings = analyzer.analyze(
            listOf(
                benchmark("GATEWAY"),
                benchmark("EXTERNAL", failureRate = 10.0)
            )
        )

        assertTrue(
            findings.any { it.severity == Severity.CRITICAL }
        )
    }

    @Test
    fun detectsPossibleSharedInstability() {
        val findings = analyzer.analyze(
            listOf(
                benchmark("GATEWAY", failureRate = 5.0),
                benchmark("EXTERNAL", failureRate = 5.0)
            )
        )

        assertTrue(
            findings.any {
                it.title == "Possible shared network instability"
            }
        )
    }

    @Test
    fun detectsPossibleUpstreamInstability() {
        val findings = analyzer.analyze(
            listOf(
                benchmark("GATEWAY"),
                benchmark("EXTERNAL", jitter = 30.0)
            )
        )

        assertTrue(
            findings.any {
                it.title == "Possible upstream instability"
            }
        )
    }

    @Test
    fun handlesMissingGateway() {
        val findings = analyzer.analyze(
            listOf(benchmark("EXTERNAL"))
        )

        assertTrue(
            findings.any {
                it.title == "Gateway data unavailable"
            }
        )
    }
}