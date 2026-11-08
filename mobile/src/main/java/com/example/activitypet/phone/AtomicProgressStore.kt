package com.example.activitypet.phone

import android.content.Context
import android.util.AtomicFile
import com.example.activitypet.engine.StoredProgress
import com.example.activitypet.engine.ProgressTransactions
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

typealias ProgressWriteResult = com.example.activitypet.engine.ProgressWriteResult

/** Two bounded private snapshots; data is fsynced before it is exposed to the UI. */
internal class AtomicProgressStore(context: Context) {
    private val primary = AtomicFile(File(context.noBackupFilesDir, "progress_v1.json"))
    private val recovery = AtomicFile(File(context.noBackupFilesDir, "progress_previous_v1.json"))
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private var lastPayload: ByteArray? = null
    private val maxBytes = 32 * 1024 * 1024

    @Synchronized
    fun load(): StoredProgress? {
        for (file in listOf(primary, recovery)) {
            val parsed = runCatching {
                val bytes = file.openRead().use { input ->
                    require(input.channel.size() in 1..maxBytes.toLong())
                    input.readBytes().also { require(it.size <= maxBytes) }
                }
                val value = json.decodeFromString<StoredProgress>(bytes.toString(Charsets.UTF_8))
                require(value.version == 1 && value.generation >= 0 && value.receipts.size <= ProgressTransactions.MAX_RECEIPTS)
                require(value.receipts.all { it.length in 1..180 })
                lastPayload = bytes
                value
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun writeFile(file: AtomicFile, bytes: ByteArray): Boolean {
        var output: FileOutputStream? = null
        return try {
            output = file.startWrite()
            output.write(bytes)
            output.fd.sync()
            file.finishWrite(output)
            // AtomicFile logs some rename errors instead of throwing; verify what readers see.
            file.openRead().use { input ->
                if (input.channel.size() != bytes.size.toLong()) return false
                val chunk = ByteArray(8192)
                var offset = 0
                while (offset < bytes.size) {
                    val count = input.read(chunk, 0, minOf(chunk.size, bytes.size - offset))
                    if (count <= 0) return false
                    for (index in 0 until count) if (chunk[index] != bytes[offset + index]) return false
                    offset += count
                }
            }
            true
        } catch (_: Exception) {
            if (output != null) file.failWrite(output)
            false
        }
    }

    @Synchronized
    fun write(value: StoredProgress): Boolean {
        val bytes = runCatching { json.encodeToString(value).toByteArray(Charsets.UTF_8) }.getOrNull() ?: return false
        if (bytes.size > maxBytes) return false
        // A valid previous snapshot survives accidental corruption of the primary.
        lastPayload?.let { if (!writeFile(recovery, it)) return false }
        if (!writeFile(primary, bytes)) return false
        lastPayload = bytes
        return true
    }

    /** Destructive reset/import must not leave old personal data in the recovery snapshot. */
    @Synchronized
    fun replace(value: StoredProgress): Boolean {
        val bytes = runCatching { json.encodeToString(value).toByteArray(Charsets.UTF_8) }.getOrNull() ?: return false
        if (bytes.size > maxBytes || !writeFile(primary, bytes)) return false
        lastPayload = bytes
        // The new primary is already durable; failure here must not publish a false rollback.
        if (!writeFile(recovery, bytes)) recovery.delete()
        return true
    }
}
