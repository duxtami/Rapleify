package com.duxtami.rapleify.data

import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Stores a single font in app-private storage. The platform must successfully decode the
 * candidate before it can replace the old file. Never use a provider's filename as a path.
 */
internal class CustomFontStore<T : Any>(
    directory: File,
    private val decode: (File) -> T?
) {
    private val font = File(directory, "rapleify-custom-font")

    fun load(): T? = if (font.isFile) decode(font) else null

    fun replace(input: InputStream): T {
        val temp = File.createTempFile("font-", ".tmp", font.parentFile)
        try {
            temp.outputStream().use { out ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    total += count
                    if (total > MAX_BYTES) throw FontTooLargeException()
                    out.write(buffer, 0, count)
                }
            }
            val signature = temp.inputStream().use { DataInputStream(it).readInt() }
            require(signature == 0x00010000 || signature == 0x4F54544F || signature == 0x74727565) {
                "Expected a TrueType or OpenType font"
            }
            val typeface = requireNotNull(decode(temp)) { "Could not decode font" }
            // A same-directory rename on Android replaces the previous file atomically.
            if (!temp.renameTo(font)) throw IOException("Unable to save font")
            return typeface
        } finally {
            temp.delete()
        }
    }

    fun remove() {
        if (font.exists() && !font.delete()) throw IOException("Unable to remove font")
    }

    companion object {
        const val MAX_BYTES = 20 * 1024 * 1024
    }
}

internal class FontTooLargeException : IOException()
