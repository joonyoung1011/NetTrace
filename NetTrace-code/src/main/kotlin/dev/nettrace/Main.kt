package dev.nettrace

import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.monitor.NetworkMonitor
import dev.nettrace.network.GatewayDetector
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss")
        .withZone(ZoneId.systemDefault())

fun main(args: Array<String>) {
    printBanner()

    val externalHost = args.firstOrNull() ?: "1.1.1.1"
    val gateway = GatewayDetector().detect()

    println("Gateway: ${gateway ?: "Not detected"}")
    println("External Host: $externalHost")
    println("Monitoring started. Press Ctrl+C to stop.\n")

    val monitor = NetworkMonitor(gateway = gateway, externalHost = externalHost)

    val monitoringThread = Thread.currentThread()

    Runtime.getRuntime().addShutdownHook(
        Thread {
            monitor.stop()
            monitoringThread.interrupt()
            println("\nMonitoring stopped.")
        }
    )

    monitor.start(::printMeasurement)
}

private fun printBanner() {
    println("================================")
    println("            NetTrace")
    println("    Network Diagnostic Tool")
    println("================================")
}

private fun printMeasurement(
    measurement: NetworkMeasurement
) {
    val result = measurement.result

    val time = timeFormatter.format(
        Instant.ofEpochMilli(result.timestampMill)
    )

    val latency = result.latencyMs?.let {
        String.format(Locale.US, "%.2f ms", it)
    } ?: "N/A"

    val duration = measurement.outageDurationMs?.let {
        " | Outage: ${it / 1000.0}s"
    } ?: ""

    println(
                "[$time] " +
                "${measurement.target.padEnd(8)} | " +
                "${result.host.padEnd(15)} | " +
                "${latency.padEnd(10)} | " +
                "${measurement.event}$duration"
    )
}