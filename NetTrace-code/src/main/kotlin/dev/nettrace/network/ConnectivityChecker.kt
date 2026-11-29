package dev.nettrace.network

import java.io.IOException
import java.util.concurrent.TimeUnit
/*
joonyoungseo@wayggstars-MacBook-Pro NetTrace-code % /sbin/ping -n -c 1 -W 2000 1.1.1.1
PING 1.1.1.1 (1.1.1.1): 56 data bytes
64 bytes from 1.1.1.1: icmp_seq=0 ttl=53 time=14.087 ms

--- 1.1.1.1 ping statistics ---
1 packets transmitted, 1 packets received, 0.0% packet loss
round-trip min/avg/max/stddev = 14.087/14.087/14.087/0.000 ms
 */
class ConnectivityChecker(
    private val timeoutMs: Long = 2000
) {

    init {
        require(timeoutMs in 1..60000) {
            "Timeout must be between 1 and 60000 ms"
        }
    }

    // Use the native macOS ping utility because Java's reachability API
    // does not directly provide ICMP round-trip latency.
    fun check(host: String): PingResult {
        require(
            host.isNotBlank() && !host.startsWith("-") && host.none { it.isWhitespace() }
        ) {
            "Invalid host"
        }

        var process: Process? = null

        return try {
            process = ProcessBuilder(
                "/sbin/ping",
                "-n",
                "-c", "1",
                "-W", timeoutMs.toString(),
                host
            )
                .redirectErrorStream(true)
                .apply { environment()["LC_ALL"] = "C" }// Force consistent English output so latency parsing is locale-independent.
                .start()

            // Allow additional time for process startup and termination
            // while preventing an unresponsive ping process from blocking monitoring.
            if (!process.waitFor(timeoutMs + 1000, TimeUnit.MILLISECONDS)) {
                failure(host, "Request timed out")
            } else {
                val output = process.inputStream
                    .bufferedReader()
                    .use { it.readText() }

                parseOutput(host, process.exitValue(), output)
            }

        } catch (e: IOException) {
            failure(host, e.message ?: "Unable to execute ping")

        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            failure(host, "Ping interrupted")

        } finally {
            process?.let {
                if (it.isAlive) {
                    it.destroyForcibly()
                }
            }
        }
    }

    internal fun parseOutput(
        host: String,
        exitCode: Int,
        output: String
    ): PingResult {

        val latency = LATENCY_REGEX
            .find(output)
            ?.groupValues
            ?.get(1)
            ?.toDoubleOrNull()

        return if (exitCode == 0 && latency != null) {
            PingResult(host = host, reachable = true, latencyMs = latency)
        } else {
            failure(host, "No valid ICMP response")
        }
    }

    private fun failure(
        host: String,
        message: String
    ): PingResult {
        return PingResult(host = host, reachable = false, latencyMs = null, error = message)
    }

    companion object {
        private val LATENCY_REGEX =
            Regex("""time=\s*(\d+(?:\.\d+)?)\s*ms""")
    }
}