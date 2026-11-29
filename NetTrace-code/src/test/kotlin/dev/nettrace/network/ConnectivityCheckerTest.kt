package dev.dev.nettrace.network

import dev.nettrace.network.ConnectivityChecker
import kotlin.test.*

class ConnectivityCheckerTest {

    private val checker = ConnectivityChecker()

    @Test
    fun successfulPing() {
        val result = checker.parseOutput(
            "1.1.1.1", 0, "64 bytes from 1.1.1.1: icmp_seq=0 ttl=57 time=12.431 ms"
        )

        assertTrue(result.reachable)
        assertEquals(12.431, result.latencyMs!!, 0.001)
        assertNull(result.error)
    }

    @Test
    fun failedPing() {
        val result = checker.parseOutput("1.1.1.1", 2, "Request timeout for icmp_seq 0"
        )

        assertFalse(result.reachable)
        assertNull(result.latencyMs)
        assertNotNull(result.error)
    }

    @Test
    fun malformedOutput() {
        val result = checker.parseOutput("1.1.1.1", 0, "Unexpected output")

        assertFalse(result.reachable)
        assertNull(result.latencyMs)
    }

    @Test
    fun invalidHost() {
        assertFailsWith<IllegalArgumentException> { checker.check("") }
    }

    @Test
    fun invalidHostOption() {
        assertFailsWith<IllegalArgumentException> { checker.check("-f") }
    }

    @Test
    fun invalidTimeout() {
        assertFailsWith<IllegalArgumentException> { ConnectivityChecker(0) }
    }
}