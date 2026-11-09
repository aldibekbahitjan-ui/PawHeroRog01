package com.example.activitypet.engine

/** World-space data shared by navigation, scenery, residents and native accessibility targets. */
data class MoonHavenPlace(
    val id: String,
    val tile: Int,
    val x: Float,
    val foot: Float,
    val height: Float,
    val entrance: VillagePoint,
    val obstacle: VillageObstacle,
)

/** Residents stay on their own bank and never obstruct the player's route. */
data class MoonHavenPatrol(
    val id: String,
    val homeId: String,
    val start: VillagePoint,
    val end: VillagePoint,
)

/**
 * A small moonlit settlement around an upper plaza and a lower garden clearing.
 * The stream is solid water except for the central bridge. Building images retain
 * their original atlas cells; only their position, scale and entrance change.
 */
object MoonHavenLayout {
    const val worldWidth = 1000f
    const val worldHeight = 1400f
    const val riverTop = 815f
    const val riverBottom = 935f
    const val bridgeLeft = 435f
    const val bridgeRight = 565f

    val spawn = VillagePoint(500f, 1080f)
    val cameraStart = VillagePoint(500f, 850f)
    val plazaCenter = VillagePoint(500f, 475f)
    val bridgeCenter = VillagePoint(500f, 875f)

    val places: List<MoonHavenPlace> = listOf(
        place("druid", 8, 225f, 245f, 205f, VillagePoint(275f, 300f)),
        place("guild", 4, 550f, 335f, 250f, VillagePoint(565f, 390f)),
        place("recruit", 5, 205f, 475f, 230f, VillagePoint(255f, 530f)),
        place("enchanter", 3, 820f, 510f, 220f, VillagePoint(765f, 565f)),
        place("forge", 0, 230f, 735f, 240f, VillagePoint(295f, 785f)),
        place("alchemy", 1, 795f, 735f, 225f, VillagePoint(735f, 785f)),
        place("storage", 2, 160f, 1090f, 170f, VillagePoint(205f, 1135f)),
        place("garden", 7, 810f, 1165f, 220f, VillagePoint(760f, 1215f)),
        place("hunter", 6, 335f, 1240f, 170f, VillagePoint(365f, 1270f)),
        place("gate", 9, 565f, 1320f, 240f, VillagePoint(565f, 1205f)),
    )

    val waterObstacles: List<VillageObstacle> = listOf(
        VillageObstacle(VillageNavigation.minX, riverTop, bridgeLeft, riverBottom),
        VillageObstacle(bridgeRight, riverTop, VillageNavigation.maxX, riverBottom),
    )
    val obstacles: List<VillageObstacle> = places.map { it.obstacle } + waterObstacles

    // Atlas row order: rabbit gardener, badger smith, owl scholar, raccoon merchant.
    val residentPatrols: List<MoonHavenPatrol> = listOf(
        MoonHavenPatrol("rabbit", "garden", VillagePoint(725f, 1210f), VillagePoint(705f, 1115f)),
        MoonHavenPatrol("badger", "forge", VillagePoint(295f, 785f), VillagePoint(390f, 765f)),
        MoonHavenPatrol("owl", "enchanter", VillagePoint(765f, 565f), VillagePoint(660f, 595f)),
        MoonHavenPatrol("raccoon", "guild", VillagePoint(565f, 410f), VillagePoint(440f, 460f)),
    )

    fun place(id: String): MoonHavenPlace? = places.firstOrNull { it.id == id }

    /** Also validates an old saved village position when upgrading the landscape. */
    fun isWalkable(point: VillagePoint): Boolean = point.x.isFinite() && point.y.isFinite() &&
        point.x in VillageNavigation.minX..VillageNavigation.maxX &&
        point.y in VillageNavigation.minY..VillageNavigation.maxY &&
        obstacles.none { point.x in it.left..it.right && point.y in it.top..it.bottom }

    private fun place(
        id: String, tile: Int, x: Float, foot: Float, height: Float, entrance: VillagePoint,
    ): MoonHavenPlace {
        val halfWidth = (height * .35f).coerceIn(60f, 96f)
        val baseHeight = (height * .30f).coerceIn(48f, 78f)
        return MoonHavenPlace(id, tile, x, foot, height, entrance,
            VillageObstacle(x - halfWidth, foot - baseHeight, x + halfWidth, foot - 8f))
    }
}
