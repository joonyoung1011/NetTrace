package dev.nettrace

import dev.nettrace.benchmark.BenchmarkAnalyzer
import dev.nettrace.benchmark.BenchmarkComparator
import dev.nettrace.benchmark.BenchmarkPrinter
import dev.nettrace.benchmark.BenchmarkResult
import dev.nettrace.benchmark.CsvReader
import dev.nettrace.diagnostics.DiagnosticAnalyzer
import dev.nettrace.logging.CsvLogger
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.monitor.NetworkMonitor
import dev.nettrace.network.GatewayDetector
import dev.nettrace.wifi.WifiInfo
import dev.nettrace.wifi.WifiInfoCollector
import dev.nettrace.wifi.WifiMetadataStore
import java.io.IOException
import java.nio.file.Path
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.system.exitProcess

private val timeFormatter = DateTimeFormatter
    .ofPattern("HH:mm:ss")
    .withZone(ZoneId.systemDefault())

fun main(args: Array<String>) {
    try {
        when (args.firstOrNull()) {
            null -> runMonitor(emptyList())
            "monitor" -> runMonitor(args.drop(1))
            "benchmark" -> runBenchmark(args.drop(1))
            "compare" -> runComparison(args.drop(1))
            "diagnose" -> runDiagnostics(args.drop(1))
            "help", "--help", "-h" -> printHelp()

            else -> throw IllegalArgumentException(
                "Unknown command: ${args.first()}. " +
                        "Use 'help' for available commands."
            )
        }
    } catch (e: IllegalArgumentException) {
        System.err.println("Error: ${e.message}")
        exitProcess(1)
    } catch (e: IOException) {
        System.err.println("File error: ${e.message}")
        exitProcess(1)
    }
}

private fun runMonitor(args: List<String>) {
    require(args.size <= 1) {
        "Usage: monitor [external-host]"
    }

    val externalHost = args.firstOrNull() ?: "1.1.1.1"

    require(
        externalHost.isNotBlank() &&
                !externalHost.startsWith("-") &&
                externalHost.none { it.isWhitespace() }
    ) {
        "Invalid external host"
    }

    printBanner()

    println("Collecting Wi-Fi information...")

    val wifiInfo = WifiInfoCollector().collect()
    val gateway = GatewayDetector().detect()

    val monitor = NetworkMonitor(
        gateway = gateway,
        externalHost = externalHost
    )

    CsvLogger().use { logger ->
        printWifiInfo(wifiInfo)
        saveWifiMetadata(logger.file, wifiInfo)

        println("\nGateway: ${gateway ?: "Not detected"}")
        println("External Host: $externalHost")
        println("Log File: ${logger.file.toAbsolutePath()}")
        println("Monitoring started. Press Ctrl+C to stop.\n")

        val monitoringThread = Thread.currentThread()
        val runtime = Runtime.getRuntime()

        val shutdownHook = Thread {
            monitor.stop()
            monitoringThread.interrupt()

            // Allow the monitoring thread to finish before JVM shutdown.
            try {
                monitoringThread.join(5000)
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
            }

            println("\nMonitoring stopped.")
            println("Log saved: ${logger.file.toAbsolutePath()}")
        }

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
                // JVM shutdown is already in progress.
            }
        }
    }
}

private fun runBenchmark(args: List<String>) {
    require(args.size == 1) {
        "Usage: benchmark <csv-file>"
    }

    val results = loadBenchmark(args[0])

    printWifiInfo(loadWifiMetadata(args[0]))
    BenchmarkPrinter.print(results)
}

private fun runComparison(args: List<String>) {
    require(args.size == 2) {
        "Usage: compare <first-csv> <second-csv>"
    }

    // Gateway addresses may differ between networks.
    val first = loadBenchmark(args[0])
        .singleOrNull { it.target == "EXTERNAL" }
        ?: throw IllegalArgumentException(
            "File A must contain one external target"
        )

    val second = loadBenchmark(args[1])
        .singleOrNull { it.target == "EXTERNAL" }
        ?: throw IllegalArgumentException(
            "File B must contain one external target"
        )

    val comparisons = BenchmarkComparator()
        .compare(first, second)

    val firstWifi = loadWifiMetadata(args[0])
    val secondWifi = loadWifiMetadata(args[1])

    println("\n========== Network Comparison ==========")

    println("A: ${args[0]}")
    println("B: ${args[1]}")
    println("Host: ${first.host}")

    println("Network A: ${formatWifiSummary(firstWifi)}")
    println("Network B: ${formatWifiSummary(secondWifi)}")

    println(
        "Samples: A=${first.totalSamples}, " +
                "B=${second.totalSamples}"
    )

    println(
        "Duration: " +
                "A=${BenchmarkPrinter.format(first.durationMs / 1000.0)}s, " +
                "B=${BenchmarkPrinter.format(second.durationMs / 1000.0)}s"
    )

    println()

    println(
        String.format(
            Locale.US,
            "%-20s %12s %12s %10s",
            "Metric",
            "A",
            "B",
            "Better"
        )
    )

    println("-".repeat(57))

    comparisons.forEach { comparison ->
        println(
            String.format(
                Locale.US,
                "%-20s %12s %12s %10s",
                comparison.metric,
                formatMetric(comparison.first, comparison.unit),
                formatMetric(comparison.second, comparison.unit),
                comparison.winner
            )
        )
    }

    println("\nLower values indicate better measured performance.")
    println("Compare sessions with similar durations and conditions.")
}

private fun runDiagnostics(args: List<String>) {
    require(args.size == 1) {
        "Usage: diagnose <csv-file>"
    }

    val results = loadBenchmark(args[0])
    val findings = DiagnosticAnalyzer().analyze(results)

    printWifiInfo(loadWifiMetadata(args[0]))
    BenchmarkPrinter.print(results)

    println("\n========== Network Diagnostics ==========")

    findings.forEach { finding ->
        println("\n[${finding.severity}] ${finding.title}")
        println(finding.description)
    }

    println("\nDiagnostic findings are suggestions, not confirmed causes.")
}

private fun loadBenchmark(file: String): List<BenchmarkResult> {
    val measurements = CsvReader().read(Path.of(file))

    return BenchmarkAnalyzer().analyze(measurements)
}

private fun saveWifiMetadata(csvFile: Path, info: WifiInfo?) {
    if (info == null) {
        return
    }

    try {
        val metadataFile = WifiMetadataStore().save(csvFile, info)

        println("Metadata File: ${metadataFile.toAbsolutePath()}")
    } catch (e: IOException) {
        // Optional metadata must not prevent connectivity monitoring.
        System.err.println(
            "Unable to save Wi-Fi metadata: ${e.message}"
        )
    }
}

private fun loadWifiMetadata(file: String): WifiInfo? {
    val path = Path.of(file)

    if (!path.fileName.toString().endsWith(".csv")) {
        return null
    }

    return WifiMetadataStore().load(path)
}

private fun printWifiInfo(info: WifiInfo?) {
    println("\n========== Wi-Fi Information ==========")

    if (info == null) {
        println("Wi-Fi information unavailable.")
        return
    }

    val status = when (info.connected) {
        true -> "Connected"
        false -> "Disconnected"
        null -> "Unknown"
    }

    println("Captured At     : ${Instant.ofEpochMilli(info.timestampMill)}")
    println("Interface       : ${info.interfaceName}")
    println("Status          : $status")
    println("SSID            : ${info.ssid ?: "N/A"}")
    println("BSSID           : ${info.bssid ?: "N/A"}")
    println("PHY Mode        : ${info.phyMode ?: "N/A"}")
    println("Channel         : ${info.channel ?: "N/A"}")
    println("Frequency Band  : ${info.frequencyBand ?: "N/A"}")
    println("Channel Width   : ${formatValue(info.channelWidthMHz, "MHz")}")
    println("Signal Strength : ${formatValue(info.rssiDbm, "dBm")}")
    println("Noise Level     : ${formatValue(info.noiseDbm, "dBm")}")
    println("SNR             : ${formatValue(info.snrDb, "dB")}")
    println("Transmit Rate   : ${formatValue(info.transmitRateMbps, "Mbps")}")
    println("MCS Index       : ${info.mcsIndex ?: "N/A"}")
    println("Security        : ${info.security ?: "N/A"}")
    println("Country Code    : ${info.countryCode ?: "N/A"}")
}

private fun formatWifiSummary(info: WifiInfo?): String {
    if (info == null) {
        return "Wi-Fi information unavailable"
    }

    if (info.connected == false) {
        return "${info.interfaceName} | Disconnected"
    }

    val ssid = info.ssid ?: "Unknown SSID"
    val band = info.frequencyBand ?: "Unknown band"
    val signal = formatValue(info.rssiDbm, "dBm")
    val channel = info.channel ?: "N/A"

    return "$ssid | $band | Channel: $channel | RSSI: $signal"
}

private fun formatValue(value: Number?, unit: String): String {
    return value?.let { "$it $unit" } ?: "N/A"
}

private fun formatMetric(value: Double?, unit: String): String {
    return value?.let {
        "${BenchmarkPrinter.format(it)} $unit"
    } ?: "N/A"
}

private fun printMeasurement(measurement: NetworkMeasurement) {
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

private fun printBanner() {
    println("================================")
    println("            NetTrace")
    println("    Network Diagnostic Tool")
    println("================================")
}

private fun printHelp() {
    printBanner()

    println(
        """
        Usage:
          NetTrace
          NetTrace monitor [external-host]
          NetTrace benchmark <csv-file>
          NetTrace compare <first-csv> <second-csv>
          NetTrace diagnose <csv-file>
          NetTrace help

        Commands:
          monitor     Monitor network connectivity in real time.
          benchmark   Calculate statistics from a CSV log.
          compare     Compare two network monitoring sessions.
          diagnose    Analyze potential network instability.
          help        Display available commands.

        Default Configuration:
          External Host: 1.1.1.1
          Target Interval: 1000 ms
          Probe Timeout: 2000 ms
          Latency Threshold: 100 ms
          Log Directory: logs/
          Wi-Fi Collection: Enabled

        Wi-Fi Information:
          Collected automatically at the beginning of each session.
          Stored separately in a .wifi.json metadata file.
          Unavailable or restricted fields are displayed as N/A.
          Existing CSV logs remain supported.

        Examples:
          NetTrace monitor 8.8.8.8
          NetTrace benchmark logs/session.csv
          NetTrace compare logs/network-a.csv logs/network-b.csv
          NetTrace diagnose logs/session.csv
        """.trimIndent()
    )
}