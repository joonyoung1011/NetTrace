package dev.nettrace.diagnostics

import dev.nettrace.benchmark.BenchmarkResult

/**
 * Produces diagnostic suggestions rather than definitive
 * conclusions because ICMP behavior alone cannot locate faults.
 */
class DiagnosticAnalyzer {

    fun analyze(
        results: List<BenchmarkResult>
    ): List<DiagnosticFinding> {

        val findings = mutableListOf<DiagnosticFinding>()

        val gateway = results.singleOrNull {
            it.target == "GATEWAY"
        }

        val external = results.singleOrNull {
            it.target == "EXTERNAL"
        }

        if (external == null) {
            return listOf(
                DiagnosticFinding(
                    Severity.WARNING,
                    "Insufficient external data",
                    "A single external benchmark is required."
                )
            )
        }

        analyzeFailureRate(external, findings)
        analyzeLatency(external, findings)
        analyzeJitter(external, findings)
        analyzeNetworkPath(gateway, external, findings)

        if (findings.isEmpty()) {
            findings.add(
                DiagnosticFinding(
                    Severity.INFO,
                    "No major instability detected",
                    "Measurements remained below diagnostic thresholds."
                )
            )
        }

        return findings
    }

    private fun analyzeFailureRate(
        result: BenchmarkResult,
        findings: MutableList<DiagnosticFinding>
    ) {
        when {
            result.failureRate >= 5.0 -> {
                findings.add(
                    DiagnosticFinding(
                        Severity.CRITICAL,
                        "High probe failure rate",
                        "Frequent failed probes may indicate " +
                                "significant network instability."
                    )
                )
            }

            result.failureRate >= 1.0 -> {
                findings.add(
                    DiagnosticFinding(
                        Severity.WARNING,
                        "Intermittent probe failures",
                        "Occasional failures may affect " +
                                "latency-sensitive applications."
                    )
                )
            }
        }
    }

    private fun analyzeLatency(
        result: BenchmarkResult,
        findings: MutableList<DiagnosticFinding>
    ) {
        val p95 = result.p95LatencyMs ?: return

        if (p95 >= 100.0) {
            findings.add(
                DiagnosticFinding(
                    Severity.WARNING,
                    "Elevated latency",
                    "P95 latency exceeds the diagnostic threshold."
                )
            )
        }
    }

    private fun analyzeJitter(
        result: BenchmarkResult,
        findings: MutableList<DiagnosticFinding>
    ) {
        val jitter = result.jitterMs ?: return

        if (jitter >= 20.0) {
            findings.add(
                DiagnosticFinding(
                    Severity.WARNING,
                    "High latency variation",
                    "Unstable response times may affect online gaming."
                )
            )
        }
    }

    private fun analyzeNetworkPath(
        gateway: BenchmarkResult?,
        external: BenchmarkResult,
        findings: MutableList<DiagnosticFinding>
    ) {
        if (gateway == null) {
            findings.add(
                DiagnosticFinding(
                    Severity.INFO,
                    "Gateway data unavailable",
                    "The network path cannot be evaluated fully."
                )
            )
            return
        }

        val gatewayUnstable = isUnstable(gateway)
        val externalUnstable = isUnstable(external)

        when {
            gatewayUnstable && externalUnstable -> {
                findings.add(
                    DiagnosticFinding(
                        Severity.WARNING,
                        "Possible shared network instability",
                        "Both targets show instability. Investigate " +
                                "the local Wi-Fi connection or shared path."
                    )
                )
            }

            !gatewayUnstable && externalUnstable -> {
                findings.add(
                    DiagnosticFinding(
                        Severity.WARNING,
                        "Possible upstream instability",
                        "The gateway appears stable while the external " +
                                "target shows instability."
                    )
                )
            }

            gatewayUnstable && !externalUnstable -> {
                findings.add(
                    DiagnosticFinding(
                        Severity.INFO,
                        "Gateway response inconsistency",
                        "The gateway may limit or deprioritize ICMP " +
                                "responses while external connectivity works."
                    )
                )
            }
        }
    }

    private fun isUnstable(result: BenchmarkResult): Boolean {

        return result.failureRate >= 1.0 ||
                (result.p95LatencyMs ?: 0.0) >= 100.0 ||
                (result.jitterMs ?: 0.0) >= 20.0
    }
}