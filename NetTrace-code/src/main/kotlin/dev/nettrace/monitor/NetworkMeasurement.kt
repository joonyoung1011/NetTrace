package dev.nettrace.monitor

import dev.nettrace.network.PingResult

data class NetworkMeasurement(
    val target: String,
    val result: PingResult,
    val event: NetworkEvent,
    val outageDurationMs: Long? = null
)