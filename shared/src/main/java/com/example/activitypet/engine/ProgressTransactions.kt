package com.example.activitypet.engine

import kotlinx.serialization.Serializable

enum class ProgressWriteResult { APPLIED, ALREADY_APPLIED, FAILED }

@Serializable
data class StoredProgress(
    val version: Int = 1,
    val state: PhoneAppState,
    val receipts: List<String> = emptyList(),
    val generation: Long = 0,
)

data class ProgressCommit(val result: ProgressWriteResult, val snapshot: StoredProgress)

/** Persist state and receipt together; a failed write never publishes either one. */
object ProgressTransactions {
    const val MAX_RECEIPTS = 8192
    private val receiptPattern = Regex("[A-Za-z0-9:_\\-.]{1,180}")
    fun apply(
        current: StoredProgress,
        receipt: String?,
        transform: (PhoneAppState) -> PhoneAppState,
        persist: (StoredProgress) -> Boolean,
    ): ProgressCommit {
        if (receipt != null && !receiptPattern.matches(receipt)) return ProgressCommit(ProgressWriteResult.FAILED, current)
        if (receipt != null && receipt in current.receipts) return ProgressCommit(ProgressWriteResult.ALREADY_APPLIED, current)
        val next = try {
            current.copy(state = transform(current.state), receipts = if (receipt == null) current.receipts else (current.receipts + receipt).takeLast(MAX_RECEIPTS))
        } catch (_: Exception) { return ProgressCommit(ProgressWriteResult.FAILED, current) }
        val saved = runCatching { persist(next) }.getOrDefault(false)
        return if (saved) ProgressCommit(ProgressWriteResult.APPLIED, next) else ProgressCommit(ProgressWriteResult.FAILED, current)
    }
}
