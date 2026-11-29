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

    private fun parseMeasurement(
        fields: List<String>
    ): NetworkMeasurement {

        require(fields.size == 8) {
            "Expected 8 CSV fields"
        }

        return NetworkMeasurement(
            target = fields[1],
            result = PingResult(
                host = fields[2],
                reachable = fields[3].toBooleanStrict(),
                latencyMs = fields[4]
                    .takeIf { it.isNotEmpty() }
                    ?.toDouble(),
                timestampMill = Instant.parse(fields[0]).toEpochMilli(),
                error = fields[7].takeIf { it.isNotEmpty() }
            ),
            event = NetworkEvent.valueOf(fields[5]),
            outageDurationMs = fields[6]
                .takeIf { it.isNotEmpty() }
                ?.toLong()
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