package com.example.activitypet.phone

import com.example.activitypet.engine.ExpeditionMechanic
import com.example.activitypet.engine.ExpeditionPoint

internal data class ExpeditionField(val id: String, val kind: ExpeditionMechanic, val center: ExpeditionPoint, val radius: Float)

/** Visible, walkable floor effects; physical scenery and healing altars are independent. */
internal fun expeditionFields(session: ExpeditionSession): List<ExpeditionField> {
    val kinds = session.definition.mechanics.filter { it in setOf(ExpeditionMechanic.POISON, ExpeditionMechanic.TRAPS, ExpeditionMechanic.FROST, ExpeditionMechanic.RUNES) }
    if (kinds.isEmpty() || session.phase == ExpeditionPhase.BOSS) return emptyList()
    val room = session.currentRoom
    val points = if (session.phase == ExpeditionPhase.ROOM && room != null) listOf(
        ExpeditionPoint(session.center.x - room.width * .22f, session.center.y - room.height * .24f),
        ExpeditionPoint(session.center.x + room.width * .22f, session.center.y + room.height * .24f),
    ) else session.layout.resources.filterIndexed { index, _ -> index % 3 == 1 }.take(6)
    return points.mapIndexed { index, point -> ExpeditionField(
        "${session.phase}:${session.objectives.currentZoneId}:${session.objectives.currentZone?.roomIndex}:$index",
        kinds[index % kinds.size], point, if (kinds[index % kinds.size] == ExpeditionMechanic.TRAPS) 62f else 88f,
    ) }
}
