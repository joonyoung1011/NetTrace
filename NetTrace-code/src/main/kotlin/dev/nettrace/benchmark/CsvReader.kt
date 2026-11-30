package dev.nettrace.benchmark

import dev.nettrace.logging.CsvLogger
import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.network.PingResult
import java.nio.file.Files
import java.nio.file.Path
import java.time.Instant

class CsvReader {

    fun read(file: Path): List<NetworkMeasurement> {
        val records = parseRecords(Files.readString(file))

        require(records.isNotEmpty()) {
            "CSV file is empty"
        }

        require(records.first().joinToString(",") == CsvLogger.HEADER) {
            "Invalid NetTrace CSV header"
        }

        return records.drop(1).mapIndexed { index, fields ->
            try {
                parseMeasurement(fields)
            } catch (e: RuntimeException) {
                throw IllegalArgumentException(
                    "Invalid CSV record ${index + 2}: ${e.message}", e
                )
            }
        }
    }

    private fun parseMeasurement(fields: List<String>): NetworkMeasurement {
        require(fields.size == 8) {
            "Expected 8 CSV fields"
        }

        val timestamp = Instant.parse(fields[0]).toEpochMilli()
        val target = fields[1]
        val host = fields[2]
        val reachable = fields[3].toBooleanStrict()
        val latency = fields[4].takeIf { it.isNotEmpty() }?.toDouble()
        val event = NetworkEvent.valueOf(fields[5])
        val outageDuration = fields[6].takeIf { it.isNotEmpty() }?.toLong()
        val error = fields[7].takeIf { it.isNotEmpty() }

        require(target == "GATEWAY" || target == "EXTERNAL") {
            "Invalid target type: $target"
        }

        require(host.isNotBlank()) {
            "Host cannot be empty"
        }

        require(latency == null || (latency.isFinite() && latency >= 0)) {
            "Latency must be finite and non-negative"
        }

        // Failed probes must not contribute to latency statistics.
        require(reachable == (latency != null)) {
            "Reachability and latency values are inconsistent"
        }

        require(outageDuration == null || outageDuration >= 0) {
            "Outage duration cannot be negative"
        }

        return NetworkMeasurement(
            target = target,
            result = PingResult(
                host = host,
                reachable = reachable,
                latencyMs = latency,
                timestampMill = timestamp,
                error = error
            ),
            event = event,
            outageDurationMs = outageDuration
        )
    }

    internal fun parseRecords(
        content: String
    ): List<List<String>> {

        val records = mutableListOf<List<String>>()
        val fields = mutableListOf<String>()
        val field = StringBuilder()

        var quoted = false
        var index = 0

        fun finishField() {
            fields.add(field.toString())
            field.clear()
        }

        fun finishRecord() {
            finishField()
            records.add(fields.toList())
            fields.clear()
        }

        // Track quoted fields because delimiters inside quotes
        // must not be interpreted as column or record boundaries.
        while (index < content.length) {
            val character = content[index]

            when {
                character == '"' -> {
                    if (
                        quoted &&
                        index + 1 < content.length &&
                        content[index + 1] == '"'
                    ) {
                        field.append('"')
                        index++
                    } else {
                        quoted = !quoted
                    }
                }

                character == ',' && !quoted -> {
                    finishField()
                }

                character == '\n' && !quoted -> {
                    finishRecord()
                }

                character == '\r' && !quoted -> {
                    finishRecord()

                    if (
                        index + 1 < content.length &&
                        content[index + 1] == '\n'
                    ) {
                        index++
                    }
                }
                else -> field.append(character)
            }
            index++
        }

        require(!quoted) {
            "Unclosed quoted CSV field"
        }

        if (field.isNotEmpty() || fields.isNotEmpty()) {
            finishRecord()
        }

        return records
    }
}