package io.github.jtayobong.homedown.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream

/** Reads and writes files the user picked. Every problem is reported as an [IOException]. */
class PresetFiles(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun read(uri: Uri): String = access { resolver.openInputStream(uri)?.use(::readLimited) }

    suspend fun write(uri: Uri, text: String) = access {
        // "t" empties the file first, in case the user chose to replace a longer one.
        resolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
    }

    private suspend fun <T : Any> access(block: () -> T?): T = withContext(Dispatchers.IO) {
        try {
            block() ?: throw IOException("the file's app didn't respond")
        } catch (e: RuntimeException) {
            // The app that holds the file can fail in any way it likes.
            throw IOException(e)
        }
    }

    private companion object {
        /** Room for hundreds of presets. */
        const val MAX_BYTES = 1_000_000

        fun readLimited(stream: InputStream): String {
            val bytes = stream.readNBytes(MAX_BYTES + 1)
            if (bytes.size > MAX_BYTES) throw IOException("too large to be a preset file")
            return bytes.decodeToString()
        }
    }
}
