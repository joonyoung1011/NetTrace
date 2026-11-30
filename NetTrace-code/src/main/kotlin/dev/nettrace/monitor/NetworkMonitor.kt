package dev.nettrace.monitor

import dev.nettrace.network.ConnectivityChecker
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Coordinates repeated gateway and external connectivity checks.
 */
class NetworkMonitor(
    private val gateway: String?,
    private val externalHost: String,
    private val intervalMs: Long = 1000,
    private val spikeThresholdMs: Double = 100.0
) {

    private val checker = ConnectivityChecker()

    @Volatile
    private var running = false

    init {
        require(intervalMs > 0) {
            "Monitoring interval must be positive"
        }
    }

    fun start(
        onMeasurement: (NetworkMeasurement) -> Unit
    ) {
        val gatewayTracker = ConnectionTracker(spikeThresholdMs)
        val externalTracker = ConnectionTracker(spikeThresholdMs)

        // Start both probes concurrently so a gateway timeout
        // does not delay the start of the external probe.
        val executor = Executors.newFixedThreadPool(2)

        running = true

        try {
            while (running && !Thread.currentThread().isInterrupted) {
                val startedAt = System.nanoTime()

                val gatewayFuture = gateway?.let { host ->
                    executor.submit(
                        Callable { checker.check(host) }
                    )
                }

                val externalFuture = executor.submit(
                    Callable { checker.check(externalHost) }
                )

                gatewayFuture?.let {
                    onMeasurement(
                        gatewayTracker.evaluate(
                            "GATEWAY",
                            it.get()
                        )
                    )
                }

                onMeasurement(
                    externalTracker.evaluate(
                        "EXTERNAL",
                        externalFuture.get()
                    )
                )

                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(
                    System.nanoTime() - startedAt
                )

                // Account for probe execution time to reduce
                // sampling drift between monitoring cycles.
                val remainingMs = intervalMs - elapsedMs

                if (running && remainingMs > 0) {
                    Thread.sleep(remainingMs)
                }
            }
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            running = false
            executor.shutdownNow()

            try {
                // Allow interrupted probe workers to release their processes.
                executor.awaitTermination(2, TimeUnit.SECONDS)
            } catch (e: InterruptedException) {
                Thread.currentThread().interrupt()
            }
        }
    }

    fun stop() {
        running = false
    }
}