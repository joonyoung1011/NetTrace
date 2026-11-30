package dev.nettrace.wifi

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonParseException
import java.io.IOException
import java.nio.file.Files
import java.util.concurrent.TimeUnit

/**
 * Collects wireless network information using native macOS utilities.
 *
 * Collection is optional so unavailable Wi-Fi information
 * does not prevent network monitoring.
 */
class WifiInfoCollector {

    fun collect(): WifiInfo? {
        val hardwarePorts = execute(
            "/usr/sbin/networksetup",
            "-listallhardwareports"
        ) ?: return null

        val interfaceName =
            parseWifiInterface(hardwarePorts) ?: return null

        val output = execute(
            "/usr/sbin/system_profiler",
            "SPAirPortDataType",
            "-json"
        ) ?: return null

        return parseOutput(output, interfaceName)
    }

    internal fun parseWifiInterface(output: String): String? {
        return WIFI_INTERFACE_REGEX
            .find(output)
            ?.groupValues
            ?.get(1)
    }

    internal fun parseOutput(
        output: String,
        interfaceName: String
    ): WifiInfo? {
        return try {
            val root = JsonParser.parseString(output).asJsonObject

            val airportData =
                root.getAsJsonArray("SPAirPortDataType")
                    ?: return null

            for (entry in airportData) {
                val interfaces = entry.asJsonObject
                    .getAsJsonArray("spairport_airport_interfaces")
                    ?: continue

                for (element in interfaces) {
                    val wifi = element.asJsonObject

                    // Ignore virtual interfaces and nearby networks.
                    if (wifi.string("_name") == interfaceName) {
                        return parseInterface(wifi, interfaceName)
                    }
                }
            }

            null
        } catch (_: JsonParseException) {
            null
        } catch (_: IllegalStateException) {
            null
        } catch (_: ClassCastException) {
            null
        }
    }

    private fun parseInterface(
        wifi: JsonObject,
        interfaceName: String
    ): WifiInfo {
        val connected = when (
            wifi.string("spairport_status_information")
        ) {
            "spairport_status_connected" -> true
            "spairport_status_disconnected",
            "spairport_status_not_connected",
            "spairport_status_off" -> false
            else -> null
        }

        val network = wifi
            .getAsJsonObject("spairport_current_network_information")
            ?: JsonObject()

        val channel = CHANNEL_REGEX.find(
            network.string("spairport_network_channel").orEmpty()
        )

        val signal = SIGNAL_REGEX.find(
            network.string("spairport_signal_noise").orEmpty()
        )

        return WifiInfo(
            interfaceName = interfaceName,
            connected = connected,
            ssid = network.string("_name")
                ?.takeUnless { it == "<redacted>" || it.isBlank() },
            phyMode = network.string("spairport_network_phymode"),
            channel = channel?.groupValues?.get(1)?.toIntOrNull(),
            frequencyBand = channel?.groupValues?.get(2),
            channelWidthMHz = channel?.groupValues?.get(3)?.toIntOrNull(),
            rssiDbm = signal?.groupValues?.get(1)?.toIntOrNull(),
            noiseDbm = signal?.groupValues?.get(2)?.toIntOrNull(),
            transmitRateMbps = network
                .string("spairport_network_rate")
                ?.toDoubleOrNull(),
            mcsIndex = network
                .string("spairport_network_mcs")
                ?.toIntOrNull(),
            security = network
                .string("spairport_security_mode")
                ?.removePrefix("spairport_security_mode_"),
            countryCode = network
                .string("spairport_network_country_code")
        )
    }

    private fun JsonObject.string(key: String): String? {
        val value = get(key) ?: return null

        return if (value.isJsonPrimitive) {
            value.asString
        } else {
            null
        }
    }

    private fun execute(vararg command: String): String? {
        var process: Process? = null

        return try {
            val outputFile = Files.createTempFile(
                "nettrace-wifi-",
                ".tmp"
            )

            try {
                // Redirect output to avoid blocking on large profiler reports.
                process = ProcessBuilder(*command)
                    .redirectOutput(outputFile.toFile())
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .apply {
                        environment()["LC_ALL"] = "C"
                    }
                    .start()

                if (!process.waitFor(15, TimeUnit.SECONDS)) {
                    return null
                }

                if (process.exitValue() != 0) {
                    return null
                }

                Files.readString(outputFile)
            } finally {
                process?.let {
                    if (it.isAlive) {
                        it.destroyForcibly()
                    }
                }

                Files.deleteIfExists(outputFile)
            }
        } catch (_: IOException) {
            null
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            null
        }
    }

    companion object {

        private val WIFI_INTERFACE_REGEX = Regex(
            """(?m)^Hardware Port:[ \t]*Wi-Fi[ \t]*\r?\nDevice:[ \t]*(\S+)"""
        )

        private val CHANNEL_REGEX = Regex(
            """(\d+)\s*\(([\d.]+GHz),\s*(\d+)MHz\)"""
        )

        private val SIGNAL_REGEX = Regex(
            """(-?\d+)\s*dBm\s*/\s*(-?\d+)\s*dBm"""
        )
    }
}