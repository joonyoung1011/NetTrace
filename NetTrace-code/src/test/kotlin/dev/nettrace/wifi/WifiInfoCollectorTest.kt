package dev.nettrace.wifi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WifiInfoCollectorTest {

    private val collector = WifiInfoCollector()

    private val sampleJson = """
        {
          "SPAirPortDataType": [
            {
              "spairport_airport_interfaces": [
                {
                  "_name": "en0",
                  "spairport_status_information":
                    "spairport_status_connected",
                  "spairport_current_network_information": {
                    "_name": "<redacted>",
                    "spairport_network_channel": "133 (6GHz, 80MHz)",
                    "spairport_network_country_code": "US",
                    "spairport_network_mcs": 11,
                    "spairport_network_phymode": "802.11ax",
                    "spairport_network_rate": 1200,
                    "spairport_security_mode":
                      "spairport_security_mode_wpa2_enterprise",
                    "spairport_signal_noise": "-48 dBm / -94 dBm"
                  }
                },
                {
                  "_name": "awdl0"
                }
              ]
            }
          ]
        }
    """.trimIndent()

    @Test
    fun detectsWifiInterface() {
        val output = """
            Hardware Port: Ethernet
            Device: en4

            Hardware Port: Wi-Fi
            Device: en0

            Hardware Port: Thunderbolt
            Device: en1
        """.trimIndent()

        assertEquals("en0", collector.parseWifiInterface(output))
    }

    @Test
    fun handlesMissingWifiInterface() {
        val output = """
            Hardware Port: Ethernet
            Device: en4
        """.trimIndent()

        assertNull(collector.parseWifiInterface(output))
    }

    @Test
    fun parsesCurrentWifiInformation() {
        val info = assertNotNull(
            collector.parseOutput(sampleJson, "en0")
        )

        assertEquals("en0", info.interfaceName)
        assertTrue(info.connected == true)
        assertEquals("802.11ax", info.phyMode)
        assertEquals(133, info.channel)
        assertEquals("6GHz", info.frequencyBand)
        assertEquals(80, info.channelWidthMHz)
        assertEquals(-48, info.rssiDbm)
        assertEquals(-94, info.noiseDbm)
        assertEquals(46, info.snrDb)
        assertEquals(1200.0, info.transmitRateMbps)
        assertEquals(11, info.mcsIndex)
        assertEquals("wpa2_enterprise", info.security)
        assertEquals("US", info.countryCode)
    }

    @Test
    fun handlesRedactedSsid() {
        val info = assertNotNull(
            collector.parseOutput(sampleJson, "en0")
        )

        assertNull(info.ssid)
        assertNull(info.bssid)
    }

    @Test
    fun parsesAvailableSsid() {
        val output = sampleJson.replace(
            "<redacted>",
            "Test Network"
        )

        val info = assertNotNull(
            collector.parseOutput(output, "en0")
        )

        assertEquals("Test Network", info.ssid)
    }

    @Test
    fun handlesMissingInterface() {
        assertNull(
            collector.parseOutput(sampleJson, "en99")
        )
    }

    @Test
    fun handlesInvalidJson() {
        assertNull(
            collector.parseOutput("invalid JSON", "en0")
        )
    }

    @Test
    fun handlesEmptyJson() {
        assertNull(
            collector.parseOutput("{}", "en0")
        )
    }

    @Test
    fun handlesMissingNetworkInformation() {
        val output = """
            {
              "SPAirPortDataType": [
                {
                  "spairport_airport_interfaces": [
                    {
                      "_name": "en0"
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val info = assertNotNull(
            collector.parseOutput(output, "en0")
        )

        assertNull(info.connected)
        assertNull(info.rssiDbm)
        assertNull(info.channel)
    }
}