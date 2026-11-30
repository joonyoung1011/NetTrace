package dev.nettrace.wifi

import com.google.gson.GsonBuilder
import com.google.gson.JsonParseException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * Stores Wi-Fi snapshots separately from measurement logs
 * to preserve compatibility with existing CSV sessions.
 */
class WifiMetadataStore {

    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .serializeNulls()
        .create()

    fun metadataPath(csvFile: Path): Path {
        val filename = csvFile.fileName.toString()

        require(filename.endsWith(".csv")) {
            "Expected a CSV session file"
        }

        return csvFile.resolveSibling(
            filename.removeSuffix(".csv") + ".wifi.json"
        )
    }

    fun save(csvFile: Path, info: WifiInfo): Path {
        val file = metadataPath(csvFile)

        Files.writeString(
            file,
            gson.toJson(info),
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE
        )

        return file
    }

    fun load(csvFile: Path): WifiInfo? {
        val file = metadataPath(csvFile)

        if (!Files.exists(file)) {
            return null
        }

        return try {
            val info = gson.fromJson(
                Files.readString(file),
                WifiInfo::class.java
            ) ?: return null

            // Gson can bypass Kotlin constructor validation.
            if (info.interfaceName.isNullOrBlank()) {
                return null
            }

            info
        } catch (_: IOException) {
            null
        } catch (_: JsonParseException) {
            null
        }
    }
}