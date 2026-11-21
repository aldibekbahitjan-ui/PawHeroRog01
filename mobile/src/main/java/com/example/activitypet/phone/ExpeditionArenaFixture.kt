package com.example.activitypet.phone

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.activitypet.engine.ExpeditionPoint

/** An instrumentation-only checkpoint, read only by the debug build. */
internal data class ExpeditionArenaFixture(val session: ExpeditionSession, val start: ExpeditionPoint)

internal val LocalExpeditionArenaFixture = staticCompositionLocalOf<ExpeditionArenaFixture?> { null }
