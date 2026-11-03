package com.example.activitypet.phone

internal enum class RogSpriteKind { FOX, GOBLIN, WOLF, SLIME, ANT, RAT_LORD, ZOMBIE, SKELETON, BANSHI, WARDEN, LICH }

internal enum class RogSpriteAction {
    IDLE,
    ATTACK,
    CAST,
    HIT,
    DIE,
    DODGE,
    PARRY,
    STUN,
}

internal object RogSpriteFrames {
    private val FOX_IDLE = intArrayOf(
        R.drawable.ph_fox_idle_01,
        R.drawable.ph_fox_idle_02,
        R.drawable.ph_fox_idle_03,
        R.drawable.ph_fox_idle_04,
        R.drawable.ph_fox_idle_05,
        R.drawable.ph_fox_idle_06,
        R.drawable.ph_fox_idle_07,
        R.drawable.ph_fox_idle_08,
        R.drawable.ph_fox_idle_09,
        R.drawable.ph_fox_idle_10,
        R.drawable.ph_fox_idle_11,
        R.drawable.ph_fox_idle_12,
        R.drawable.ph_fox_idle_13,
        R.drawable.ph_fox_idle_14,
        R.drawable.ph_fox_idle_15,
        R.drawable.ph_fox_idle_16,
    )

    private val FOX_ATTACK = intArrayOf(
        R.drawable.ph_fox_attack_01,
        R.drawable.ph_fox_attack_02,
        R.drawable.ph_fox_attack_03,
        R.drawable.ph_fox_attack_04,
        R.drawable.ph_fox_attack_05,
        R.drawable.ph_fox_attack_06,
        R.drawable.ph_fox_attack_07,
        R.drawable.ph_fox_attack_08,
        R.drawable.ph_fox_attack_09,
        R.drawable.ph_fox_attack_10,
        R.drawable.ph_fox_attack_11,
        R.drawable.ph_fox_attack_12,
        R.drawable.ph_fox_attack_13,
        R.drawable.ph_fox_attack_14,
        R.drawable.ph_fox_attack_15,
        R.drawable.ph_fox_attack_16,
    )

    private val FOX_CAST = intArrayOf(
        R.drawable.ph_fox_cast_01,
        R.drawable.ph_fox_cast_02,
        R.drawable.ph_fox_cast_03,
        R.drawable.ph_fox_cast_04,
        R.drawable.ph_fox_cast_05,
        R.drawable.ph_fox_cast_06,
        R.drawable.ph_fox_cast_07,
        R.drawable.ph_fox_cast_08,
        R.drawable.ph_fox_cast_09,
        R.drawable.ph_fox_cast_10,
    )

    private val FOX_HIT = intArrayOf(
        R.drawable.ph_fox_hit_01,
        R.drawable.ph_fox_hit_02,
        R.drawable.ph_fox_hit_03,
        R.drawable.ph_fox_hit_04,
        R.drawable.ph_fox_hit_05,
        R.drawable.ph_fox_hit_06,
    )

    private val FOX_DIE = intArrayOf(
        R.drawable.ph_fox_die_01,
        R.drawable.ph_fox_die_02,
        R.drawable.ph_fox_die_03,
        R.drawable.ph_fox_die_04,
        R.drawable.ph_fox_die_05,
        R.drawable.ph_fox_die_06,
        R.drawable.ph_fox_die_07,
        R.drawable.ph_fox_die_08,
        R.drawable.ph_fox_die_09,
        R.drawable.ph_fox_die_10,
    )

    private val ANT_ATTACK = intArrayOf(
        R.drawable.ph_ant_attack_01,
        R.drawable.ph_ant_attack_02,
        R.drawable.ph_ant_attack_03,
        R.drawable.ph_ant_attack_04,
        R.drawable.ph_ant_attack_05,
        R.drawable.ph_ant_attack_06,
        R.drawable.ph_ant_attack_07,
        R.drawable.ph_ant_attack_08,
        R.drawable.ph_ant_attack_09,
        R.drawable.ph_ant_attack_10,
    )

    private val ANT_CAST = intArrayOf(
        R.drawable.ph_ant_cast_01,
        R.drawable.ph_ant_cast_02,
        R.drawable.ph_ant_cast_03,
        R.drawable.ph_ant_cast_04,
        R.drawable.ph_ant_cast_05,
        R.drawable.ph_ant_cast_06,
        R.drawable.ph_ant_cast_07,
        R.drawable.ph_ant_cast_08,
        R.drawable.ph_ant_cast_09,
        R.drawable.ph_ant_cast_10,
    )

    private val ANT_HIT = intArrayOf(
        R.drawable.ph_ant_hit_01,
        R.drawable.ph_ant_hit_02,
        R.drawable.ph_ant_hit_03,
        R.drawable.ph_ant_hit_04,
        R.drawable.ph_ant_hit_05,
        R.drawable.ph_ant_hit_06,
        R.drawable.ph_ant_hit_07,
        R.drawable.ph_ant_hit_08,
        R.drawable.ph_ant_hit_09,
        R.drawable.ph_ant_hit_10,
    )

    private val RAT_ATTACK = intArrayOf(
        R.drawable.ph_ratlord_attack_01,
        R.drawable.ph_ratlord_attack_02,
        R.drawable.ph_ratlord_attack_03,
        R.drawable.ph_ratlord_attack_04,
        R.drawable.ph_ratlord_attack_05,
        R.drawable.ph_ratlord_attack_06,
        R.drawable.ph_ratlord_attack_07,
        R.drawable.ph_ratlord_attack_08,
        R.drawable.ph_ratlord_attack_09,
        R.drawable.ph_ratlord_attack_10,
    )

    private val RAT_CAST = intArrayOf(
        R.drawable.ph_ratlord_cast_01,
        R.drawable.ph_ratlord_cast_02,
        R.drawable.ph_ratlord_cast_03,
        R.drawable.ph_ratlord_cast_04,
        R.drawable.ph_ratlord_cast_05,
        R.drawable.ph_ratlord_cast_06,
        R.drawable.ph_ratlord_cast_07,
        R.drawable.ph_ratlord_cast_08,
        R.drawable.ph_ratlord_cast_09,
        R.drawable.ph_ratlord_cast_10,
    )

    private val RAT_HIT = intArrayOf(
        R.drawable.ph_ratlord_hit_01,
        R.drawable.ph_ratlord_hit_02,
        R.drawable.ph_ratlord_hit_03,
        R.drawable.ph_ratlord_hit_04,
        R.drawable.ph_ratlord_hit_05,
        R.drawable.ph_ratlord_hit_06,
        R.drawable.ph_ratlord_hit_07,
        R.drawable.ph_ratlord_hit_08,
        R.drawable.ph_ratlord_hit_09,
        R.drawable.ph_ratlord_hit_10,
    )

    // Dead Lake character sprites (normalized to a shared 512x512 transparent canvas).
    private val DEADLAKE_ZOMBIE_ATTACK = intArrayOf(
        R.drawable.ph_deadlake_zombie_attack_01,
        R.drawable.ph_deadlake_zombie_attack_02,
        R.drawable.ph_deadlake_zombie_attack_03,
        R.drawable.ph_deadlake_zombie_attack_04,
        R.drawable.ph_deadlake_zombie_attack_05,
        R.drawable.ph_deadlake_zombie_attack_06,
        R.drawable.ph_deadlake_zombie_attack_07,
        R.drawable.ph_deadlake_zombie_attack_08,
        R.drawable.ph_deadlake_zombie_attack_09,
        R.drawable.ph_deadlake_zombie_attack_10,
        R.drawable.ph_deadlake_zombie_attack_11,
        R.drawable.ph_deadlake_zombie_attack_12,
    )

    private val DEADLAKE_ZOMBIE_HIT = intArrayOf(
        R.drawable.ph_deadlake_zombie_hit_01,
        R.drawable.ph_deadlake_zombie_hit_02,
        R.drawable.ph_deadlake_zombie_hit_03,
        R.drawable.ph_deadlake_zombie_hit_04,
        R.drawable.ph_deadlake_zombie_hit_05,
        R.drawable.ph_deadlake_zombie_hit_06,
        R.drawable.ph_deadlake_zombie_hit_07,
        R.drawable.ph_deadlake_zombie_hit_08,
        R.drawable.ph_deadlake_zombie_hit_09,
        R.drawable.ph_deadlake_zombie_hit_10,
    )

    private val DEADLAKE_SKELETON_ATTACK = intArrayOf(
        R.drawable.ph_deadlake_skeleton_attack_01,
        R.drawable.ph_deadlake_skeleton_attack_02,
        R.drawable.ph_deadlake_skeleton_attack_03,
        R.drawable.ph_deadlake_skeleton_attack_04,
        R.drawable.ph_deadlake_skeleton_attack_05,
        R.drawable.ph_deadlake_skeleton_attack_06,
        R.drawable.ph_deadlake_skeleton_attack_07,
        R.drawable.ph_deadlake_skeleton_attack_08,
        R.drawable.ph_deadlake_skeleton_attack_09,
        R.drawable.ph_deadlake_skeleton_attack_10,
    )

    private val DEADLAKE_SKELETON_HIT = intArrayOf(
        R.drawable.ph_deadlake_skeleton_hit_01,
        R.drawable.ph_deadlake_skeleton_hit_02,
        R.drawable.ph_deadlake_skeleton_hit_03,
        R.drawable.ph_deadlake_skeleton_hit_04,
        R.drawable.ph_deadlake_skeleton_hit_05,
        R.drawable.ph_deadlake_skeleton_hit_06,
        R.drawable.ph_deadlake_skeleton_hit_07,
        R.drawable.ph_deadlake_skeleton_hit_08,
        R.drawable.ph_deadlake_skeleton_hit_09,
    )

    private val DEADLAKE_BANSHI_ATTACK = intArrayOf(
        R.drawable.ph_deadlake_banshi_attack_01,
        R.drawable.ph_deadlake_banshi_attack_02,
        R.drawable.ph_deadlake_banshi_attack_03,
        R.drawable.ph_deadlake_banshi_attack_04,
        R.drawable.ph_deadlake_banshi_attack_05,
        R.drawable.ph_deadlake_banshi_attack_06,
        R.drawable.ph_deadlake_banshi_attack_07,
        R.drawable.ph_deadlake_banshi_attack_08,
        R.drawable.ph_deadlake_banshi_attack_09,
    )

    private val DEADLAKE_BANSHI_HIT = intArrayOf(
        R.drawable.ph_deadlake_banshi_hit_01,
        R.drawable.ph_deadlake_banshi_hit_02,
        R.drawable.ph_deadlake_banshi_hit_03,
        R.drawable.ph_deadlake_banshi_hit_04,
        R.drawable.ph_deadlake_banshi_hit_05,
        R.drawable.ph_deadlake_banshi_hit_06,
        R.drawable.ph_deadlake_banshi_hit_07,
        R.drawable.ph_deadlake_banshi_hit_08,
        R.drawable.ph_deadlake_banshi_hit_09,
        R.drawable.ph_deadlake_banshi_hit_10,
    )

    private val DEADLAKE_WARDEN_ATTACK = intArrayOf(
        R.drawable.ph_deadlake_warden_attack_01,
        R.drawable.ph_deadlake_warden_attack_02,
        R.drawable.ph_deadlake_warden_attack_03,
        R.drawable.ph_deadlake_warden_attack_04,
        R.drawable.ph_deadlake_warden_attack_05,
        R.drawable.ph_deadlake_warden_attack_06,
        R.drawable.ph_deadlake_warden_attack_07,
        R.drawable.ph_deadlake_warden_attack_08,
        R.drawable.ph_deadlake_warden_attack_09,
        R.drawable.ph_deadlake_warden_attack_10,
    )

    private val DEADLAKE_WARDEN_CAST = intArrayOf(
        R.drawable.ph_deadlake_warden_cast_01,
        R.drawable.ph_deadlake_warden_cast_02,
        R.drawable.ph_deadlake_warden_cast_03,
        R.drawable.ph_deadlake_warden_cast_04,
        R.drawable.ph_deadlake_warden_cast_05,
        R.drawable.ph_deadlake_warden_cast_06,
        R.drawable.ph_deadlake_warden_cast_07,
        R.drawable.ph_deadlake_warden_cast_08,
        R.drawable.ph_deadlake_warden_cast_09,
        R.drawable.ph_deadlake_warden_cast_10,
    )

    private val DEADLAKE_WARDEN_HIT = intArrayOf(
        R.drawable.ph_deadlake_warden_hit_01,
        R.drawable.ph_deadlake_warden_hit_02,
        R.drawable.ph_deadlake_warden_hit_03,
        R.drawable.ph_deadlake_warden_hit_04,
        R.drawable.ph_deadlake_warden_hit_05,
        R.drawable.ph_deadlake_warden_hit_06,
        R.drawable.ph_deadlake_warden_hit_07,
        R.drawable.ph_deadlake_warden_hit_08,
        R.drawable.ph_deadlake_warden_hit_09,
        R.drawable.ph_deadlake_warden_hit_10,
    )

    private val DEADLAKE_LICH_ATTACK = intArrayOf(
        R.drawable.ph_deadlake_lich_attack_01,
        R.drawable.ph_deadlake_lich_attack_02,
        R.drawable.ph_deadlake_lich_attack_03,
        R.drawable.ph_deadlake_lich_attack_04,
        R.drawable.ph_deadlake_lich_attack_05,
        R.drawable.ph_deadlake_lich_attack_06,
        R.drawable.ph_deadlake_lich_attack_07,
        R.drawable.ph_deadlake_lich_attack_08,
        R.drawable.ph_deadlake_lich_attack_09,
        R.drawable.ph_deadlake_lich_attack_10,
    )

    private val DEADLAKE_LICH_CAST = intArrayOf(
        R.drawable.ph_deadlake_lich_cast_01,
        R.drawable.ph_deadlake_lich_cast_02,
        R.drawable.ph_deadlake_lich_cast_03,
        R.drawable.ph_deadlake_lich_cast_04,
        R.drawable.ph_deadlake_lich_cast_05,
        R.drawable.ph_deadlake_lich_cast_06,
        R.drawable.ph_deadlake_lich_cast_07,
        R.drawable.ph_deadlake_lich_cast_08,
        R.drawable.ph_deadlake_lich_cast_09,
        R.drawable.ph_deadlake_lich_cast_10,
    )

    private val DEADLAKE_LICH_HIT = intArrayOf(
        R.drawable.ph_deadlake_lich_hit_01,
        R.drawable.ph_deadlake_lich_hit_02,
        R.drawable.ph_deadlake_lich_hit_03,
        R.drawable.ph_deadlake_lich_hit_04,
        R.drawable.ph_deadlake_lich_hit_05,
        R.drawable.ph_deadlake_lich_hit_06,
        R.drawable.ph_deadlake_lich_hit_07,
        R.drawable.ph_deadlake_lich_hit_08,
        R.drawable.ph_deadlake_lich_hit_09,
        R.drawable.ph_deadlake_lich_hit_10,
    )

    private val GOBLIN_ATTACK = intArrayOf(
        R.drawable.ph_goblin_attack_01,
        R.drawable.ph_goblin_attack_02,
        R.drawable.ph_goblin_attack_03,
        R.drawable.ph_goblin_attack_04,
        R.drawable.ph_goblin_attack_05,
        R.drawable.ph_goblin_attack_06,
        R.drawable.ph_goblin_attack_07,
        R.drawable.ph_goblin_attack_08,
        R.drawable.ph_goblin_attack_09,
        R.drawable.ph_goblin_attack_10,
    )

    private val GOBLIN_HIT = intArrayOf(
        R.drawable.ph_goblin_hit_01,
        R.drawable.ph_goblin_hit_02,
        R.drawable.ph_goblin_hit_03,
        R.drawable.ph_goblin_hit_04,
        R.drawable.ph_goblin_hit_05,
        R.drawable.ph_goblin_hit_06,
        R.drawable.ph_goblin_hit_07,
        R.drawable.ph_goblin_hit_08,
        R.drawable.ph_goblin_hit_09,
        R.drawable.ph_goblin_hit_10,
    )

    private val SLIME_ATTACK = intArrayOf(
        R.drawable.ph_slime_attack_01,
        R.drawable.ph_slime_attack_02,
        R.drawable.ph_slime_attack_03,
        R.drawable.ph_slime_attack_04,
        R.drawable.ph_slime_attack_05,
        R.drawable.ph_slime_attack_06,
        R.drawable.ph_slime_attack_07,
        R.drawable.ph_slime_attack_08,
        R.drawable.ph_slime_attack_09,
        R.drawable.ph_slime_attack_10,
    )

    private val SLIME_HIT = intArrayOf(
        R.drawable.ph_slime_hit_01,
        R.drawable.ph_slime_hit_02,
        R.drawable.ph_slime_hit_03,
        R.drawable.ph_slime_hit_04,
        R.drawable.ph_slime_hit_05,
        R.drawable.ph_slime_hit_06,
    )

    private val WOLF_ATTACK = intArrayOf(
        R.drawable.ph_wolf_attack_01,
        R.drawable.ph_wolf_attack_02,
        R.drawable.ph_wolf_attack_03,
        R.drawable.ph_wolf_attack_04,
        R.drawable.ph_wolf_attack_05,
        R.drawable.ph_wolf_attack_06,
        R.drawable.ph_wolf_attack_07,
        R.drawable.ph_wolf_attack_08,
        R.drawable.ph_wolf_attack_09,
        R.drawable.ph_wolf_attack_10,
    )

    private val WOLF_HIT = intArrayOf(
        R.drawable.ph_wolf_hit_01,
        R.drawable.ph_wolf_hit_02,
        R.drawable.ph_wolf_hit_03,
        R.drawable.ph_wolf_hit_04,
        R.drawable.ph_wolf_hit_05,
        R.drawable.ph_wolf_hit_06,
        R.drawable.ph_wolf_hit_07,
    )

    fun frames(kind: RogSpriteKind, action: RogSpriteAction): IntArray = when (kind) {
        RogSpriteKind.FOX -> when (action) {
            RogSpriteAction.IDLE, RogSpriteAction.DODGE, RogSpriteAction.STUN -> FOX_IDLE
            RogSpriteAction.ATTACK, RogSpriteAction.PARRY -> FOX_ATTACK
            RogSpriteAction.CAST -> FOX_CAST
            RogSpriteAction.HIT -> FOX_HIT
            RogSpriteAction.DIE -> FOX_DIE
        }
        RogSpriteKind.GOBLIN -> enemyFrames(action, GOBLIN_ATTACK, GOBLIN_HIT)
        RogSpriteKind.WOLF -> enemyFrames(action, WOLF_ATTACK, WOLF_HIT)
        RogSpriteKind.SLIME -> enemyFrames(action, SLIME_ATTACK, SLIME_HIT)
        RogSpriteKind.ANT -> when (action) {
            RogSpriteAction.CAST -> ANT_CAST
            RogSpriteAction.HIT, RogSpriteAction.DIE -> ANT_HIT
            else -> ANT_ATTACK
        }
        RogSpriteKind.RAT_LORD -> when (action) {
            RogSpriteAction.CAST -> RAT_CAST
            RogSpriteAction.HIT, RogSpriteAction.DIE -> RAT_HIT
            else -> RAT_ATTACK
        }
        RogSpriteKind.ZOMBIE -> enemyFrames(action, DEADLAKE_ZOMBIE_ATTACK, DEADLAKE_ZOMBIE_HIT)
        RogSpriteKind.SKELETON -> enemyFrames(action, DEADLAKE_SKELETON_ATTACK, DEADLAKE_SKELETON_HIT)
        RogSpriteKind.BANSHI -> enemyFrames(action, DEADLAKE_BANSHI_ATTACK, DEADLAKE_BANSHI_HIT)
        RogSpriteKind.WARDEN -> when (action) {
            RogSpriteAction.CAST -> DEADLAKE_WARDEN_CAST
            RogSpriteAction.HIT, RogSpriteAction.DIE -> DEADLAKE_WARDEN_HIT
            else -> DEADLAKE_WARDEN_ATTACK
        }
        RogSpriteKind.LICH -> when (action) {
            RogSpriteAction.CAST -> DEADLAKE_LICH_CAST
            RogSpriteAction.HIT, RogSpriteAction.DIE -> DEADLAKE_LICH_HIT
            else -> DEADLAKE_LICH_ATTACK
        }
    }

    private fun enemyFrames(
        action: RogSpriteAction,
        attack: IntArray,
        hit: IntArray,
    ): IntArray = when (action) {
        RogSpriteAction.HIT, RogSpriteAction.DIE -> hit
        else -> attack
    }
}
