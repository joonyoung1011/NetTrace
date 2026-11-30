package dev.nettrace.wifi

import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.FileAlreadyExistsException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNull
import kotlin.test.assertFailsWith

class WifiMetadataStoreTest {

    @TempDir
    lateinit var tempDirectory: Path

    private val store = WifiMetadataStore()

    private val sampleInfo = WifiInfo(
        interfaceName = "en0",
        connected = true,
        phyMode = "802.11ax",
        channel = 133,
        frequencyBand = "6GHz",
        channelWidthMHz = 80,
        rssiDbm = -48,
        noiseDbm = -94,
        transmitRateMbps = 1200.0,
        timestampMill = 1000L
    )

    @Test
    fun generatesMetadataPath() {
        val csv = tempDirectory.resolve("session.csv")

        assertEquals(
            tempDirectory.resolve("session.wifi.json"),
            store.metadataPath(csv)
        )
    }

    @Test
    fun savesMetadataFile() {
        val csv = tempDirectory.resolve("session.csv")

        val metadata = store.save(csv, sampleInfo)

        assertTrue(Files.exists(metadata))
    }

    @Test
    fun preservesInformationAfterSerialization() {
        val csv = tempDirectory.resolve("session.csv")

        store.save(csv, sampleInfo)

        val loaded = store.load(csv)

        assertEquals(sampleInfo, loaded)
        assertEquals(46, loaded?.snrDb)
    }

    @Test
    fun handlesMissingMetadata() {
        val csv = tempDirectory.resolve("old-session.csv")

        assertNull(store.load(csv))
    }

    @Test
    fun handlesInvalidJson() {
        val csv = tempDirectory.resolve("session.csv")

        Files.writeString(
            store.metadataPath(csv),
            "{invalid JSON"
        )

        assertNull(store.load(csv))
    }

    @Test
    fun handlesMissingInterfaceName() {
        val csv = tempDirectory.resolve("session.csv")

        Files.writeString(
            store.metadataPath(csv),
            "{}"
        )

        assertNull(store.load(csv))
    }

    @Test
    fun preventsMetadataOverwrite() {
        val csv = tempDirectory.resolve("session.csv")

        store.save(csv, sampleInfo)

        assertFailsWith<FileAlreadyExistsException> {
            store.save(csv, sampleInfo)
        }
    }

    @Test
    fun preservesUnavailableFields() {
        val csv = tempDirectory.resolve("session.csv")

        val info = WifiInfo(
            interfaceName = "en0",
            connected = null
        )

        store.save(csv, info)

        assertEquals(info, store.load(csv))
    }

    @Test
    fun rejectsInvalidFileExtension() {
        assertFailsWith<IllegalArgumentException> {
            store.metadataPath(
                tempDirectory.resolve("session.txt")
            )
        }
    }
}