package com.example.activitypet.phone

import android.content.Context
import android.util.AtomicFile
import com.example.activitypet.engine.SurvivorPendingResult
import com.example.activitypet.engine.SurvivorStoredResult
import com.example.activitypet.engine.SurvivorResultCodec
import java.io.File
import java.io.FileOutputStream

/** Small durable result handoff. It never reconstructs an incomplete world from a seed. */
internal class SurvivorResultStore(context: Context) {
    private val file = AtomicFile(File(context.noBackupFilesDir, FILE_NAME))

    fun load(): SurvivorStoredResult = synchronized(lock) {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) return@synchronized SurvivorStoredResult()
        file.openRead().use { stream ->
            val bytes = stream.readBytesBounded(SurvivorResultCodec.MAX_BYTES)
            SurvivorResultCodec.decode(bytes)
        }
    }

    fun start(id: String, generation: Long): Boolean = synchronized(lock) {
        val old = runCatching { load() }.getOrNull() ?: return@synchronized false
        if (old.pending != null || old.activeRunId != null) return@synchronized false
        write(SurvivorStoredResult(activeRunId = id, generation = generation))
    }

    fun stage(result: SurvivorPendingResult): Boolean = synchronized(lock) {
        if (!result.valid()) return@synchronized false
        val old = runCatching { load() }.getOrNull() ?: return@synchronized false
        if (old.activeRunId != result.runId || old.generation != result.generation) return@synchronized false
        if (old.pending != null) return@synchronized old.pending == result
        write(old.copy(pending = result))
    }

    fun clear(id: String): Boolean = synchronized(lock) {
        val old = runCatching { load() }.getOrNull() ?: return@synchronized false
        if (old.activeRunId == null) return@synchronized true
        if (old.activeRunId != id) return@synchronized false
        write(SurvivorStoredResult(generation = old.generation))
    }

    private fun write(value: SurvivorStoredResult): Boolean {
        var stream: FileOutputStream? = null
        return try {
            val bytes = SurvivorResultCodec.encode(value)
            stream = file.startWrite()
            stream.write(bytes)
            stream.fd.sync()
            file.finishWrite(stream)
            // AtomicFile may log a failed rename rather than throw. Do not acknowledge
            // the handoff unless the authoritative record is the one just written.
            load() == value
        } catch (_: Exception) {
            stream?.let { runCatching { file.failWrite(it) } }
            false
        }
    }

    private fun java.io.InputStream.readBytesBounded(limit: Int): ByteArray {
        val bytes = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            require(bytes.size() + count <= limit) { "Survivor result too large" }
            bytes.write(buffer, 0, count)
        }
        return bytes.toByteArray()
    }

    companion object {
        const val FILE_NAME = "survivor_result_v1.json"
        fun clearAll(context: Context) = synchronized(lock) {
            AtomicFile(File(context.noBackupFilesDir, FILE_NAME)).delete()
        }
        private val lock = Any()
    }
}
