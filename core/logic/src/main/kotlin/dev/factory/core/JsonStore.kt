package dev.factory.core

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Saves one value as a JSON file. Enough for apps with up to a few thousand records.
 * A write goes to a temp file first, so a crash can't leave a half-written file behind.
 */
class JsonStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
    private val default: T,
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): T {
        if (!file.exists()) return default
        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (e: SerializationException) {
            // Keep the unreadable file so that support can recover it, then start clean.
            file.copyTo(File(file.path + ".bad"), overwrite = true)
            default
        }
    }

    @Throws(IOException::class)
    fun save(value: T) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(json.encodeToString(serializer, value))
        Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
}
