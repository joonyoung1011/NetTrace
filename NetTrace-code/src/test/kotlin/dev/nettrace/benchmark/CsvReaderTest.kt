package dev.nettrace.benchmark

import dev.nettrace.logging.CsvLogger
import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.network.PingResult
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.*

class CsvReaderTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun readsLoggedMeasurement() {
        val measurement = NetworkMeasurement(
            target = "EXTERNAL",
            result = PingResult(
                host = "1.1.1.1",
                reachable = true,
                latencyMs = 15.5,
                timestampMill = 1000L
            ),
            event = NetworkEvent.NORMAL
        )

        val file = CsvLogger(directory).use { logger ->
            logger.log(measurement)
            logger.file
        }

        val results = CsvReader().read(file)

        assertEquals(listOf(measurement), results)
    }

    @Test
    fun parsesQuotedFields() {
        val records = CsvReader().parseRecords(
            "a,\"hello,world\",\"hello\"\"world\"\n"
        )

        assertEquals(
            listOf("a", "hello,world", "hello\"world"),
            records.single()
        )
    }

    @Test
    fun parsesMultilineFields() {
        val records = CsvReader().parseRecords(
            "a,\"first\nsecond\",b\n"
        )

        assertEquals(
            listOf("a", "first\nsecond", "b"),
            records.single()
        )
    }

    @Test
    fun rejectsUnclosedQuotes() {
        assertFailsWith<IllegalArgumentException> {
            CsvReader().parseRecords("a,\"unfinished")
        }
    }
}