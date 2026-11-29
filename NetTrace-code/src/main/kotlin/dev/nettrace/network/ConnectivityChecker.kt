package dev.nettrace.network

import java.io.IOException
import java.util.concurrent.TimeUnit

class ConnectivityChecker(
    private val timeoutMs: Long = 2000
) {

    init {
        require(timeoutMs in 1..60000) {
            "Timeout must be between 1 and 60000 ms"
        }
    }

    fun check(host: String): PingResult {
        require(
            host.isNotBlank() &&
                    !host.startsWith("-") &&
                    host.none { it.isWhitespace() }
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
                .apply { environment()["LC_ALL"] = "C" }
                .start()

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