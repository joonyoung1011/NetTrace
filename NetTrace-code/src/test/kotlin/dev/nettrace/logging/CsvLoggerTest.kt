package dev.nettrace.logging

import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.monitor.NetworkMeasurement
import dev.nettrace.network.PingResult
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.*

class CsvLoggerTest {

    @TempDir
    lateinit var tempDirectory: Path

    @Test
    fun createsCsvFile() {
        CsvLogger(tempDirectory).use { logger ->
            assertTrue(Files.exists(logger.file))
        }
    }

    @Test
    fun writesHeader() {
        CsvLogger(tempDirectory).use { logger ->
            assertEquals(
                CsvLogger.HEADER,
                Files.readAllLines(logger.file).first()
            )
        }
    }

    @Test
    fun writesSuccessfulMeasurement() {
        CsvLogger(tempDirectory).use { logger ->

            val measurement = NetworkMeasurement(
                target = "EXTERNAL",
                result = PingResult(
                    host = "1.1.1.1",
                    reachable = true,
                    latencyMs = 15.5,
                    timestampMill = 0L
                ),
                event = NetworkEvent.NORMAL
            )

            logger.log(measurement)

            val lines = Files.readAllLines(logger.file)

            assertEquals(2, lines.size)

            assertEquals(
                "1970-01-01T00:00:00Z," +
                        "EXTERNAL,1.1.1.1,true,15.5,NORMAL,,",
                lines[1]
            )
        }
    }

    @Test
    fun writesFailedMeasurement() {
        CsvLogger(tempDirectory).use { logger ->

            val measurement = NetworkMeasurement(
                target = "EXTERNAL",
                result = PingResult(
                    host = "1.1.1.1",
                    reachable = false,
                    latencyMs = null,
                    timestampMill = 0L,
                    error = "Request timed out"
                ),
                event = NetworkEvent.CONNECTION_LOST,
                outageDurationMs = 0L
            )

            logger.log(measurement)

            assertEquals(
                "1970-01-01T00:00:00Z," +
                        "EXTERNAL,1.1.1.1,false,," +
                        "CONNECTION_LOST,0,Request timed out",
                Files.readAllLines(logger.file)[1]
            )
        }
    }

    @Test
    fun escapesComma() {
        CsvLogger(tempDirectory).use { logger ->
            assertEquals(
                "\"hello,world\"",
                logger.escape("hello,world")
            )
        }
    }

    @Test
    fun escapesQuotes() {
        CsvLogger(tempDirectory).use { logger ->
            assertEquals(
                "\"hello\"\"world\"",
                logger.escape("hello\"world")
            )
        }
    }

    @Test
    fun createsUniqueFiles() {
        CsvLogger(tempDirectory).use { first ->
            CsvLogger(tempDirectory).use { second ->
                assertNotEquals(first.file, second.file)
            }
        }
    }

    @Test
    fun closesSafely() {
        val logger = CsvLogger(tempDirectory)

        logger.close()
        logger.close()
    }

    @Test
    fun rejectsLoggingAfterClose() {
        val logger = CsvLogger(tempDirectory)

        logger.close()

        val measurement = NetworkMeasurement(
            "EXTERNAL",
            PingResult("1.1.1.1", true, 10.0),
            NetworkEvent.NORMAL
        )

        assertFailsWith<IllegalStateException> {
            logger.log(measurement)
        }
    }
}