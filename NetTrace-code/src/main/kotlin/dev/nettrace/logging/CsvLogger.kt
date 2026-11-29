package dev.nettrace.logging

import dev.nettrace.monitor.NetworkMeasurement
import java.io.BufferedWriter
import java.io.Closeable
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Stores timestamped measurements in a CSV file for each monitoring session.
 */
class CsvLogger(directory: Path = Path.of("logs")) : Closeable {

    val file: Path

    private val writer: BufferedWriter
    private var closed = false

    init {
        Files.createDirectories(directory)

        val timestamp = LocalDateTime.now().format(
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        )

        // Prevent collisions between sessions started
        // within the same second.
        val sessionId = UUID.randomUUID().toString().take(8)

        file = directory.resolve(
            "nettrace_${timestamp}_${sessionId}.csv"
        )

        writer = Files.newBufferedWriter(
            file,
            Charsets.UTF_8,
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE
        )

        try {
            writer.write(HEADER)
            writer.newLine()
            writer.flush()
        } catch (e: Exception) {
            writer.close()
            throw e
        }
    }

    @Synchronized
    fun log(measurement: NetworkMeasurement) {
        check(!closed) {
            "CSV logger is already closed"
        }

        val result = measurement.result

        val fields = listOf(
            Instant.ofEpochMilli(result.timestampMill).toString(),
            measurement.target,
            result.host,
            result.reachable.toString(),
            result.latencyMs?.toString() ?: "",
            measurement.event.name,
            measurement.outageDurationMs?.toString() ?: "",
            result.error ?: ""
        )

        writer.write(
            fields.joinToString(",") { escape(it) }
        )

        writer.newLine()

        // Minimize buffered data loss if monitoring
        // terminates unexpectedly.
        writer.flush()
    }

    internal fun escape(value: String): String {
        // Quoted fields preserve delimiters and line breaks
        // without changing the CSV column structure.
        return if (
            value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        ) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    @Synchronized
    override fun close() {
        if (!closed) {
            closed = true
            writer.close()
        }
    }

    companion object {
        const val HEADER =
            "timestamp,target,host,reachable,latency_ms," + "event,outage_duration_ms,error"
    }
}