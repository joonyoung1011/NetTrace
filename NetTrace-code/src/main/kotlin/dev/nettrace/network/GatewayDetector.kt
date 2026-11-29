package dev.nettrace.network

import java.io.IOException
import java.util.concurrent.TimeUnit

/*
joonyoungseo@wayggstars-MacBook-Pro NetTrace-code % /sbin/route -n get default
   route to: default
destination: default
       mask: default
    gateway: 100.70.48.1
  interface: en0
      flags: <UP,GATEWAY,DONE,STATIC,PRCLONING,GLOBAL>
 recvpipe  sendpipe  ssthresh  rtt,msec    rttvar  hopcount      mtu     expire
       0         0         0         0         0         0      1500         0
 */

// Detect the default gateway dynamically instead of assuming
// that every network uses the same router address.
class GatewayDetector {

    fun detect(): String? {

        var process: Process? = null

        return try {
            process = ProcessBuilder("/sbin/route", "-n", "get", "default")
                .redirectErrorStream(true)
                .apply {
                    // Keep command output consistent across system locales.
                    environment()["LC_ALL"] = "C"
                }
                .start()

            // Prevent an unresponsive system command from blocking NetTrace.
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                null
            } else if (process.exitValue() != 0) {
                null
            } else {
                val output = process.inputStream
                    .bufferedReader()
                    .use { it.readText() }
                parseGateway(output)
            }
        } catch (e: IOException) {
            null
        } catch (e: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        } finally {
            process?.let {
                if (it.isAlive) {
                    it.destroyForcibly()
                }
            }
        }
    }

    internal fun parseGateway(output: String): String? {
        return GATEWAY_REGEX
            .find(output)
            ?.groupValues
            ?.get(1)
    }

    companion object {
        // Match the gateway field independently of indentation
        // and the ordering of other routing information.
        private val GATEWAY_REGEX = Regex("""(?m)^[ \t]*gateway:[ \t]*(\S+)""")
    }

}