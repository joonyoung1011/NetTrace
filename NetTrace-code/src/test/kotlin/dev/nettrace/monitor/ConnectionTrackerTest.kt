package dev.dev.nettrace.monitor

import dev.nettrace.monitor.ConnectionTracker
import dev.nettrace.monitor.NetworkEvent
import dev.nettrace.network.PingResult
import kotlin.test.*

class ConnectionTrackerTest {

    private val tracker = ConnectionTracker()
    private val host = "1.1.1.1"

    @Test
    fun normalConnection() {
        val result = tracker.evaluate("EXTERNAL", PingResult(host, true, 20.0))

        assertEquals(NetworkEvent.NORMAL, result.event)
        assertNull(result.outageDurationMs)
    }

    @Test
    fun latencySpike() {
        val result = tracker.evaluate("EXTERNAL", PingResult(host, true, 150.0))

        assertEquals(NetworkEvent.LATENCY_SPIKE, result.event)
    }

    @Test
    fun latencyThresholdBoundary() {
        val result = tracker.evaluate("EXTERNAL", PingResult(host, true, 100.0))

        assertEquals(NetworkEvent.LATENCY_SPIKE, result.event)
    }

    @Test
    fun connectionLost() {
        val result = tracker.evaluate("EXTERNAL", PingResult(host, false, null, 1000L))

        assertEquals(NetworkEvent.CONNECTION_LOST, result.event)
        assertEquals(0L, result.outageDurationMs)
    }

    @Test
    fun connectionDown() {
        tracker.evaluate("EXTERNAL", PingResult(host, false, null, 1000L))

        val result = tracker.evaluate("EXTERNAL", PingResult(host, false, null, 3000L))

        assertEquals(NetworkEvent.CONNECTION_DOWN, result.event)
        assertEquals(2000L, result.outageDurationMs)
    }

    @Test
    fun connectionRestored() {
        tracker.evaluate("EXTERNAL", PingResult(host, false, null, 1000L))

        val result = tracker.evaluate("EXTERNAL", PingResult(host, true, 15.0, 11000L))

        assertEquals(NetworkEvent.CONNECTION_RESTORED, result.event)
        assertEquals(10000L, result.outageDurationMs)
    }

    @Test
    fun normalAfterRecovery() {
        tracker.evaluate("EXTERNAL", PingResult(host, false, null, 1000L))
        tracker.evaluate("EXTERNAL", PingResult(host, true, 15.0, 2000L))

        val result = tracker.evaluate("EXTERNAL", PingResult(host, true, 15.0, 3000L))

        assertEquals(NetworkEvent.NORMAL, result.event)
        assertNull(result.outageDurationMs)
    }

    @Test
    fun invalidThreshold() {
        assertFailsWith<IllegalArgumentException> {
            ConnectionTracker(0.0)
        }
    }
}