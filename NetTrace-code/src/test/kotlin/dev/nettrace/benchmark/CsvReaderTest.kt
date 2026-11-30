package dev.nettrace.benchmark

import dev.nettrace.logging.CsvLogger
import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.network.PingResult
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class CsvReaderTest {

    @TempDir
    lateinit var directory: Path

    private fun assertInvalidRecord(record: String) {
        val file = directory.resolve("invalid.csv")

        Files.writeString(
            file,
            CsvLogger.HEADER + "\n" + record + "\n"
        )

        assertFailsWith<IllegalArgumentException> {
            CsvReader().read(file)
        }
    }

    @Test
    fun rejectsNegativeLatency() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,EXTERNAL,1.1.1.1,true,-10,NORMAL,,"
        )
    }

    @Test
    fun rejectsNonFiniteLatency() {
        for (latency in listOf("NaN", "Infinity", "-Infinity")) {
            assertInvalidRecord(
                "2026-11-29T00:00:00Z,EXTERNAL,1.1.1.1,true,$latency,NORMAL,,"
            )
        }
    }

    @Test
    fun rejectsMissingLatencyForSuccessfulProbe() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,EXTERNAL,1.1.1.1,true,,NORMAL,,"
        )
    }

    @Test
    fun rejectsLatencyForFailedProbe() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,EXTERNAL,1.1.1.1,false,10,CONNECTION_LOST,0,"
        )
    }

    @Test
    fun rejectsNegativeOutageDuration() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,EXTERNAL,1.1.1.1,false,,CONNECTION_DOWN,-1000,"
        )
    }

    @Test
    fun rejectsInvalidTarget() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,UNKNOWN,1.1.1.1,true,10,NORMAL,,"
        )
    }

    @Test
    fun rejectsEmptyHost() {
        assertInvalidRecord(
            "2026-11-29T00:00:00Z,EXTERNAL,,true,10,NORMAL,,"
        )
    }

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