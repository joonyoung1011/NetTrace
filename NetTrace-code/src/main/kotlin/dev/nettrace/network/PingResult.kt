package dev.nettrace.network

data class PingResult(
    val host: String,
    val reachable: Boolean,
    val latencyMs: Double?,
    val timestampMill: Long = System.currentTimeMillis(),
    val error: String? = null,
)
