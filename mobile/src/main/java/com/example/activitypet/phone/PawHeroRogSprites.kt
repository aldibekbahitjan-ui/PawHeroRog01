package com.example.activitypet.phone

/** Stable combat identities. Their art is shared with the rest of the moonlit world. */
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

/** Four deliberately different silhouettes: compact bandit, heavy warden, tall hunter, floating witch. */
internal val RogSpriteKind.moonAtlasRow: Int
    get() = when (this) {
        RogSpriteKind.GOBLIN, RogSpriteKind.ZOMBIE -> 0
        RogSpriteKind.ANT, RogSpriteKind.WARDEN -> 1
        RogSpriteKind.WOLF, RogSpriteKind.SKELETON -> 2
        RogSpriteKind.SLIME, RogSpriteKind.RAT_LORD, RogSpriteKind.BANSHI, RogSpriteKind.LICH -> 3
        RogSpriteKind.FOX -> 0
    }

internal val RogSpriteKind.moonRoleTitle: String
    get() = when (moonAtlasRow) {
        0 -> "Терновый разбойник"
        1 -> "Каменный страж"
        2 -> "Сумеречный охотник"
        else -> "Ведьма колоколов"
    }

/** Dedicated hero action rows; idle, dodge and parry keep their directional walk poses. */
internal val RogSpriteAction.moonHeroActionRow: Int?
    get() = when (this) {
        RogSpriteAction.ATTACK -> 0
        RogSpriteAction.CAST -> 1
        RogSpriteAction.HIT -> 2
        RogSpriteAction.DIE -> 3
        else -> null
    }
