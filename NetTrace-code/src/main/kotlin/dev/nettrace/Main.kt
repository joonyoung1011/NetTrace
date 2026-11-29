package dev.nettrace

import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.monitor.NetworkMonitor
import dev.nettrace.network.GatewayDetector
import dev.nettrace.logging.CsvLogger
import dev.nettrace.benchmark.BenchmarkAnalyzer
import dev.nettrace.benchmark.BenchmarkPrinter
import dev.nettrace.benchmark.CsvReader

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.io.IOException
import java.nio.file.Path

private val timeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss")
        .withZone(ZoneId.systemDefault())

fun runMonitor(args: Array<String>) {
    printBanner()

    val externalHost = args.firstOrNull() ?: "1.1.1.1"
    val gateway = GatewayDetector().detect()

    val monitor = NetworkMonitor(
        gateway = gateway,
        externalHost = externalHost
    )

    try {
        CsvLogger().use { logger ->

            println("Gateway: ${gateway ?: "Not detected"}")
            println("External Host: $externalHost")
            println("Log File: ${logger.file.toAbsolutePath()}")
            println("Monitoring started. Press Ctrl+C to stop.\n")

            val monitoringThread = Thread.currentThread()

            val shutdownHook = Thread {
                monitor.stop()
                monitoringThread.interrupt()

                // Give the monitoring thread time to finish
                // writing its current measurement.
                monitoringThread.join(3000)

                logger.close()

                println("\nMonitoring stopped.")
                println("Log saved: ${logger.file.toAbsolutePath()}")
            }

            val runtime = Runtime.getRuntime()
            runtime.addShutdownHook(shutdownHook)

            try {
                monitor.start { measurement ->
                    logger.log(measurement)
                    printMeasurement(measurement)
                }
            } finally {
                try {
                    runtime.removeShutdownHook(shutdownHook)
                } catch (_: IllegalStateException) {
                }
            }
        }
    } catch (e: IOException) {
        System.err.println("Logging failed: ${e.message}")
    }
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

fun main(args: Array<String>) {
    try {
        when (args.firstOrNull()) {
            "benchmark" -> runBenchmark(args.drop(1))
            "help", "--help", "-h" -> printHelp()
            else -> runMonitor(args)
        }
    } catch (e: IllegalArgumentException) {
        System.err.println("Error: ${e.message}")
    } catch (e: IOException) {
        System.err.println("File error: ${e.message}")
    }
}

private fun runBenchmark(args: List<String>) {
    require(args.size == 1) {
        "Usage: benchmark <csv-file>"
    }

    val measurements = CsvReader().read(Path.of(args[0]))
    val results = BenchmarkAnalyzer().analyze(measurements)

    BenchmarkPrinter.print(results)
}

private fun printHelp() {
    println(
        """
        NetTrace - Network Diagnostic Tool

        Usage:
          NetTrace
          NetTrace <external-host>
          NetTrace benchmark <csv-file>
          NetTrace help
        """.trimIndent()
    )
}