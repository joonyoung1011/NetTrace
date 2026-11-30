package dev.nettrace.wifi

/**
 * Represents a snapshot of wireless network conditions.
 *
 * Fields are nullable because macOS may restrict access
 * to certain wireless network information.
 */
data class WifiInfo(
    val interfaceName: String,
    val connected: Boolean?,
    val ssid: String? = null,
    val bssid: String? = null,
    val phyMode: String? = null,
    val channel: Int? = null,
    val frequencyBand: String? = null,
    val channelWidthMHz: Int? = null,
    val rssiDbm: Int? = null,
    val noiseDbm: Int? = null,
    val transmitRateMbps: Double? = null,
    val mcsIndex: Int? = null,
    val security: String? = null,
    val countryCode: String? = null,
    val timestampMill: Long = System.currentTimeMillis()
) {
    val snrDb: Int?
        get() {
            val signal = rssiDbm ?: return null
            val noise = noiseDbm ?: return null

            return signal - noise
        }
}