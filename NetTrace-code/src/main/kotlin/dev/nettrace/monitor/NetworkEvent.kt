package dev.nettrace.monitor

enum class NetworkEvent {
    NORMAL,
    LATENCY_SPIKE,
    CONNECTION_LOST,
    CONNECTION_DOWN,
    CONNECTION_RESTORED
}