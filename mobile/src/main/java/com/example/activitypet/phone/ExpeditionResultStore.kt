package com.example.activitypet.phone

import android.content.Context
import android.util.AtomicFile
import com.example.activitypet.engine.ExpeditionJournalRules
import com.example.activitypet.engine.ExpeditionResult
import com.example.activitypet.engine.ExpeditionResultCodec
import com.example.activitypet.engine.ExpeditionStoredResult
import java.io.File
import java.io.FileOutputStream

/** Durable terminal-result handoff. An active marker contains no checkpoint of a live map. */
internal class ExpeditionResultStore(context: Context) {
    private val file = AtomicFile(File(context.applicationContext.noBackupFilesDir, FILE_NAME))

    fun load(): ExpeditionStoredResult = synchronized(lock) {
        if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) {
            return@synchronized ExpeditionStoredResult()
        }
        file.openRead().use { input ->
            val bytes = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(4096)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(bytes.size() + count <= ExpeditionResultCodec.MAX_BYTES) { "Expedition journal is too large" }
                bytes.write(buffer, 0, count)
            }
            ExpeditionResultCodec.decode(bytes.toByteArray())
        }
    }

    fun start(runId: String, generation: Long, levelId: Int): Boolean = synchronized(lock) {
        transform { ExpeditionJournalRules.start(it, runId, generation, levelId) }
    }

    fun stage(result: ExpeditionResult): Boolean = synchronized(lock) {
        transform { ExpeditionJournalRules.stage(it, result) }
    }

    fun clear(runId: String): Boolean = synchronized(lock) {
        transform { ExpeditionJournalRules.clear(it, runId) }
    }

    private fun transform(change: (ExpeditionStoredResult) -> ExpeditionStoredResult?): Boolean {
        val before = runCatching { load() }.getOrNull() ?: return false
        val after = change(before) ?: return false
        return before == after || write(after)
    }

    private fun write(value: ExpeditionStoredResult): Boolean {
        var stream: FileOutputStream? = null
        return try {
            val bytes = ExpeditionResultCodec.encode(value)
            stream = file.startWrite()
            stream.write(bytes)
            stream.fd.sync()
            file.finishWrite(stream)
            // Android may log a rename failure without throwing. Acknowledge only a read-back match.
            load() == value
        } catch (_: Exception) {
            stream?.let { runCatching { file.failWrite(it) } }
            false
        }
    }

    companion object {
        const val FILE_NAME = "expedition_result_v1.json"
        private val lock = Any()
        fun clearAll(context: Context) = synchronized(lock) {
            AtomicFile(File(context.applicationContext.noBackupFilesDir, FILE_NAME)).delete()
        }
    }
}
