package dev.nettrace.benchmark

import kotlin.test.*

class BenchmarkComparatorTest {

    private val comparator = BenchmarkComparator()

    @Test
    fun firstNetworkWins() {
        val result = comparator.compareMetric(
            "Latency", 10.0, 20.0, "ms"
        )

        assertEquals("A", result.winner)
    }

    @Test
    fun secondNetworkWins() {
        val result = comparator.compareMetric(
            "Latency", 30.0, 20.0, "ms"
        )

        assertEquals("B", result.winner)
    }

    @Test
    fun equalResults() {
        val result = comparator.compareMetric(
            "Latency", 20.0, 20.0, "ms"
        )

        assertEquals("TIE", result.winner)
    }

    @Test
    fun handlesMissingData() {
        val result = comparator.compareMetric(
            "Latency", null, 20.0, "ms"
        )

        assertEquals("N/A", result.winner)
    }
}