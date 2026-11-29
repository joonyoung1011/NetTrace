package dev.nettrace.diagnostics

enum class Severity {
    INFO,
    WARNING,
    CRITICAL
}

data class DiagnosticFinding(
    val severity: Severity,
    val title: String,
    val description: String
)