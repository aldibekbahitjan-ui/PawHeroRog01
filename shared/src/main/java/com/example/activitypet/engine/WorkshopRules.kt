package com.example.activitypet.engine

import kotlinx.serialization.Serializable

enum class WorkshopClass { WARRIOR, MAGE }
enum class WorkshopSlot { WEAPON, ARMOR }

/** Percentage fields are whole percentage points, never multipliers. */
@Serializable
data class WorkshopBonuses(
    val attackBonus: Int = 0,
    val maxHpBonus: Int = 0,
    val damageReductionPercent: Int = 0,
    val dodgePercent: Int = 0,
    val critPercent: Int = 0,
    val ultimateGainBonus: Int = 0,
    val moveSpeedPercent: Int = 0,
) {
    operator fun plus(other: WorkshopBonuses) = WorkshopBonuses(
        attackBonus + other.attackBonus, maxHpBonus + other.maxHpBonus,
        damageReductionPercent + other.damageReductionPercent, dodgePercent + other.dodgePercent,
        critPercent + other.critPercent, ultimateGainBonus + other.ultimateGainBonus,
        moveSpeedPercent + other.moveSpeedPercent,
    )

    fun atLevel(level: Int): WorkshopBonuses {
        val safe = level.coerceIn(0, WorkshopRules.MAX_GEAR_LEVEL)
        return WorkshopBonuses(attackBonus * safe, maxHpBonus * safe,
            damageReductionPercent * safe, dodgePercent * safe, critPercent * safe,
            ultimateGainBonus * safe, moveSpeedPercent * safe)
    }
}

/** Durable once-per-run snapshot; changing equipment later cannot rewrite an active run. */
@Serializable
data class WorkshopRunPreparation(
    val runId: String,
    val potionId: String = "",
    val combatKit: CombatKit = CombatKit.SPIRIT_DEFAULT,
    val bonuses: WorkshopBonuses = WorkshopBonuses(),
    val gearIds: List<String> = emptyList(),
)

data class WorkshopGear(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val heroClass: WorkshopClass,
    val slot: WorkshopSlot,
    val requiredForgeLevel: Int,
    val recipe: Map<String, Int>,
    val baseBonuses: WorkshopBonuses,
)

data class WorkshopPotion(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val recipe: Map<String, Int>,
    val bonuses: WorkshopBonuses,
    val requiredAlchemyLevel: Int = 1,
)

data class WorkshopMaterial(
    val id: String,
    val titleRu: String,
    val titleEn: String,
    val descriptionRu: String,
    val descriptionEn: String,
    val icon: String,
) {
    val sourceRu: String get() = descriptionRu
    val sourceEn: String get() = descriptionEn
}

/** Shared by the village and both games: recipes, slots, consumption and bounded loot. */
object WorkshopRules {
    const val MAX_GEAR_LEVEL = 3
    const val MAX_RUN_PREPARATIONS = 32
    const val MAX_POTIONS = 1000
    private val runIdPattern = Regex("[A-Za-z0-9:_-]{1,140}")

    val gear = listOf(
        WorkshopGear("iron_sword", "Клинок рассвета", "Dawnblade", "+2 атаки, +1% критического удара за уровень.", "+2 attack, +1% critical chance per level.", WorkshopClass.WARRIOR, WorkshopSlot.WEAPON, 1,
            mapOf("wood" to 6, "ironScrap" to 8), WorkshopBonuses(attackBonus = 2, critPercent = 1)),
        WorkshopGear("warden_breaker", "Клык хранителя", "Warden's Fang", "+4 атаки, +2% критического удара за уровень.", "+4 attack, +2% critical chance per level.", WorkshopClass.WARRIOR, WorkshopSlot.WEAPON, 2,
            mapOf("ironScrap" to 14, "spiritShard" to 3, "wardenSeal" to 1), WorkshopBonuses(attackBonus = 4, critPercent = 2)),
        WorkshopGear("scout_armor", "Доспех следопыта", "Scout Armour", "+10 здоровья, +2% уклонения за уровень.", "+10 health, +2% dodge per level.", WorkshopClass.WARRIOR, WorkshopSlot.ARMOR, 1,
            mapOf("stone" to 10, "ironScrap" to 6), WorkshopBonuses(maxHpBonus = 10, dodgePercent = 2)),
        WorkshopGear("guardian_plate", "Латы лунной стражи", "Moonwatch Plate", "+16 здоровья, 4% защиты от урона за уровень.", "+16 health, 4% damage reduction per level.", WorkshopClass.WARRIOR, WorkshopSlot.ARMOR, 2,
            mapOf("stone" to 16, "ironScrap" to 12, "graveBone" to 4), WorkshopBonuses(maxHpBonus = 16, damageReductionPercent = 4)),
        WorkshopGear("ember_staff", "Посох тлеющей звезды", "Emberstar Staff", "+3 атаки, +1 заряда способности за уровень.", "+3 attack, +1 ability charge per level.", WorkshopClass.MAGE, WorkshopSlot.WEAPON, 1,
            mapOf("wood" to 8, "runeDust" to 6), WorkshopBonuses(attackBonus = 3, ultimateGainBonus = 1)),
        WorkshopGear("lunar_wand", "Жезл полумесяца", "Crescent Wand", "+4 атаки, +3% крита, +1 заряда способности за уровень.", "+4 attack, +3% critical chance, +1 ability charge per level.", WorkshopClass.MAGE, WorkshopSlot.WEAPON, 2,
            mapOf("runeDust" to 12, "spiritShard" to 3, "lichSigil" to 1), WorkshopBonuses(attackBonus = 4, critPercent = 3, ultimateGainBonus = 1)),
        WorkshopGear("astral_robe", "Мантия звёздной пыли", "Stardust Robe", "+10 здоровья, +2% уклонения, +1 заряда способности за уровень.", "+10 health, +2% dodge, +1 ability charge per level.", WorkshopClass.MAGE, WorkshopSlot.ARMOR, 1,
            mapOf("wood" to 6, "runeDust" to 6, "toxicSpores" to 4), WorkshopBonuses(maxHpBonus = 10, dodgePercent = 2, ultimateGainBonus = 1)),
        WorkshopGear("frostweave_mantle", "Покров инея", "Frostweave Mantle", "+14 здоровья, 3% защиты, +2 заряда способности за уровень.", "+14 health, 3% damage reduction, +2 ability charge per level.", WorkshopClass.MAGE, WorkshopSlot.ARMOR, 2,
            mapOf("graveBone" to 8, "runeDust" to 10, "swampHeart" to 1), WorkshopBonuses(maxHpBonus = 14, damageReductionPercent = 3, ultimateGainBonus = 2)),
    )

    val potions = listOf(
        WorkshopPotion("moonstep_potion", "Лунный шаг", "Moonstep", "+6% уклонения; в порталах +12% скорости передвижения. На один забег.", "+6% dodge; +12% movement speed in portals. One run.",
            mapOf("moonHerb" to 2), WorkshopBonuses(dodgePercent = 6, moveSpeedPercent = 12)),
        WorkshopPotion("bloodroot_tonic", "Настой кровокорня", "Bloodroot Tonic", "+3 атаки и +12 максимального здоровья на один забег.", "+3 attack and +12 maximum health for one run.",
            mapOf("bloodHerb" to 2), WorkshopBonuses(attackBonus = 3, maxHpBonus = 12)),
        WorkshopPotion("frostguard_elixir", "Иней хранителя", "Frostguard", "12% защиты от урона и +10 здоровья на один забег.", "12% damage reduction and +10 health for one run.",
            mapOf("frostHerb" to 2), WorkshopBonuses(maxHpBonus = 10, damageReductionPercent = 12)),
        WorkshopPotion("hunters_brew", "Зелье зоркого охотника", "Hunter's Brew", "+8% критического удара и +2 атаки на один забег.", "+8% critical chance and +2 attack for one run.",
            mapOf("bloodHerb" to 1, "moonHerb" to 1), WorkshopBonuses(attackBonus = 2, critPercent = 8)),
        WorkshopPotion("focus_potion", "Эссенция ясности", "Focus Essence", "+4% крита; +4 заряда ультимейта в походе, быстрее способности в порталах. На один забег.", "+4% critical chance; +4 ultimate charge in expeditions, faster abilities in portals. One run.",
            mapOf("moonHerb" to 1, "frostHerb" to 1), WorkshopBonuses(critPercent = 4, ultimateGainBonus = 4)),
    )

    val materials = listOf(
        WorkshopMaterial("wood", "Лунная древесина", "Moonwood", "Поход: гоблины и волки. Порталы: разведчики. Для рукоятей и построек.", "Expeditions: goblins and wolves. Portals: scouts. Handles and buildings.", "🪵"),
        WorkshopMaterial("slime", "Светящаяся слизь", "Glimmer Slime", "Поход: слизни и Крысиный король. Порталы: разведчики и Крысиный король. Для построек.", "Expeditions: slimes and Rat Lord. Portals: scouts and Rat Lord. Buildings.", "🟢"),
        WorkshopMaterial("stone", "Ночной камень", "Nightstone", "Поход: муравьи, слизни и Хранитель. Порталы: танки и чемпионы. Для брони и построек.", "Expeditions: ants, slimes and Warden. Portals: tanks and champions. Armour and buildings.", "🪨"),
        WorkshopMaterial("ironScrap", "Лунное железо", "Moon Iron", "Поход: гоблины, скелеты и Хранитель. Порталы: танки, элита и чемпионы. Для клинков и лат.", "Expeditions: goblins, skeletons and Warden. Portals: tanks, elites and champions. Blades and plate.", "⚙️"),
        WorkshopMaterial("runeDust", "Рунная пыль", "Rune Dust", "Поход: банши и лич. Порталы: заклинатели, элита и боссы. Для посохов и мантий.", "Expeditions: banshees and lich. Portals: casters, elites and bosses. Staffs and robes.", "✨"),
        WorkshopMaterial("spiritShard", "Осколок духа", "Spirit Shard", "Поход: банши и лич. Порталы: заклинатели, элита и боссы. Для редкого оружия.", "Expeditions: banshees and lich. Portals: casters, elites and bosses. Rare weapons.", "💠"),
        WorkshopMaterial("toxicSpores", "Сумеречные споры", "Twilight Spores", "Поход: муравьи, зомби и Крысиный король. Порталы: болотные разведчики и боссы. Для зачарованной ткани.", "Expeditions: ants, zombies and Rat Lord. Portals: swamp scouts and bosses. Enchanted fabric.", "🍄"),
        WorkshopMaterial("graveBone", "Древняя кость", "Ancient Bone", "Поход: волки, зомби и скелеты. Порталы: танки Мёртвого озера и Могильный страж. Для брони.", "Expeditions: wolves, zombies and skeletons. Portals: Dead Lake tanks and Grave Warden. Armour.", "🦴"),
        WorkshopMaterial("wardenSeal", "Печать хранителя", "Warden Seal", "Поход: Хранитель. Порталы: Могильный страж. Для Клыка хранителя.", "Expeditions: Warden. Portals: Grave Warden. Warden's Fang.", "🛡️"),
        WorkshopMaterial("swampHeart", "Сердце трясины", "Swamp Heart", "Поход: Крысиный король. Порталы: Болотная матриарх. Для Покрова инея.", "Expeditions: Rat Lord. Portals: Swamp Matriarch. Frostweave Mantle.", "💚"),
        WorkshopMaterial("lichSigil", "Сигил лича", "Lich Sigil", "Поход: лич. Порталы: Рунный лич. Для Жезла полумесяца.", "Expeditions: lich. Portals: Rune Lich. Crescent Wand.", "🔮"),
    )

    // Once a specialist's workshop exists, spending the last discovery material
    // must not make that specialist disappear or lock later building upgrades.
    fun forgeUnlocked(meta: RpgMetaState): Boolean = meta.forgeBuilt || meta.graveBone > 0 || meta.wardenSeal > 0
    fun alchemyUnlocked(meta: RpgMetaState): Boolean = meta.alchemyBuilt || meta.toxicSpores > 0 || meta.swampHeart > 0
    fun heroClass(kit: CombatKit) = if (kit == CombatKit.MAGE_CASTER) WorkshopClass.MAGE else WorkshopClass.WARRIOR
    fun item(id: String) = gear.firstOrNull { it.id == id }
    fun potion(id: String) = potions.firstOrNull { it.id == id }
    fun canonicalPotionId(id: String): String = when (id) {
        "minor_healing_flask" -> "bloodroot_tonic"
        "swamp_walker_elixir" -> "moonstep_potion"
        "thorn_guard_draught" -> "frostguard_elixir"
        else -> id
    }
    fun level(meta: RpgMetaState, id: String): Int = if (item(id) == null || id !in meta.craftedForgeItemIds) 0
        else (meta.forgeItemLevels[id] ?: 1).coerceIn(1, MAX_GEAR_LEVEL)

    fun capacity(meta: RpgMetaState): Int = when ((if (meta.storageBuilt) meta.storageLevel else 0).coerceIn(0, 7)) {
        0 -> 25; 1 -> 100; 2 -> 250; 3 -> 500; 4 -> 1000; 5 -> 2000; 6 -> 4000; else -> 7500
    }

    fun count(meta: RpgMetaState, id: String): Int = when (id) {
        "wood" -> meta.wood; "slime" -> meta.slime; "stone" -> meta.stone; "ironScrap" -> meta.ironScrap
        "runeDust" -> meta.runeDust; "spiritShard" -> meta.spiritShard; "toxicSpores" -> meta.toxicSpores
        "graveBone" -> meta.graveBone; "wardenSeal" -> meta.wardenSeal; "swampHeart" -> meta.swampHeart
        "lichSigil" -> meta.lichSigil; "moonHerb" -> meta.moonHerb; "bloodHerb" -> meta.bloodHerb
        "frostHerb" -> meta.frostHerb; "moonSeeds" -> meta.moonSeeds; "bloodSeeds" -> meta.bloodSeeds
        "frostSeeds" -> meta.frostSeeds; else -> 0
    }

    private val resourceIds = materials.map { it.id }.toSet() + setOf("moonHerb", "bloodHerb", "frostHerb", "moonSeeds", "bloodSeeds", "frostSeeds")
    fun canAfford(meta: RpgMetaState, recipe: Map<String, Int>): Boolean = recipe.isNotEmpty() &&
        recipe.all { (id, amount) -> id in resourceIds && amount > 0 && count(meta, id) >= amount }

    private fun change(meta: RpgMetaState, values: Map<String, Int>, spending: Boolean): RpgMetaState {
        fun next(id: String): Int {
            val value = count(meta, id).toLong() + (values[id]?.toLong() ?: 0L) * if (spending) -1L else 1L
            val maximum = when {
                id.endsWith("Seeds") -> 99
                id in MaterialRetentionRules.ids -> MaterialRetentionRules.limit(meta)
                else -> capacity(meta)
            }
            return value.coerceIn(0L, maximum.toLong()).toInt()
        }
        return meta.copy(wood = next("wood"), slime = next("slime"), stone = next("stone"), ironScrap = next("ironScrap"),
            runeDust = next("runeDust"), spiritShard = next("spiritShard"), toxicSpores = next("toxicSpores"), graveBone = next("graveBone"),
            wardenSeal = next("wardenSeal"), swampHeart = next("swampHeart"), lichSigil = next("lichSigil"),
            moonHerb = next("moonHerb"), bloodHerb = next("bloodHerb"), frostHerb = next("frostHerb"),
            moonSeeds = next("moonSeeds"), bloodSeeds = next("bloodSeeds"), frostSeeds = next("frostSeeds"))
    }

    fun normalize(meta: RpgMetaState): RpgMetaState {
        val owned = meta.craftedForgeItemIds.distinct().take(1000)
        val levels = gear.filter { it.id in owned }.associate { it.id to level(meta, it.id) }
        val candidates = if (meta.workshopSchemaVersion < 1) {
            gear.filter { it.id in owned }.groupBy { it.heroClass to it.slot }.values.map { choices ->
                choices.maxBy { it.requiredForgeLevel * 10 + (levels[it.id] ?: 1) }.id
            }
        } else meta.equippedForgeItemIds
        val slots = mutableSetOf<Pair<WorkshopClass, WorkshopSlot>>()
        val equipped = candidates.filter { id -> item(id)?.let { it.id in owned && slots.add(it.heroClass to it.slot) } == true }.take(4)
        val stock = meta.brewedPotionIds.map(::canonicalPotionId).take(MAX_POTIONS)
        val selected = canonicalPotionId(meta.selectedPotionId).takeIf { potion(it) != null && it in stock }.orEmpty()
        return meta.copy(workshopSchemaVersion = 1, craftedForgeItemIds = owned, forgeItemLevels = levels,
            equippedForgeItemIds = equipped, brewedPotionIds = stock, selectedPotionId = selected,
            workshopRunPreparations = meta.workshopRunPreparations.filter { validPreparation(it) }.distinctBy { it.runId }.takeLast(MAX_RUN_PREPARATIONS))
    }

    fun costForLevel(id: String, targetLevel: Int): Map<String, Int> =
        if (targetLevel in 1..MAX_GEAR_LEVEL) item(id)?.recipe?.mapValues { (_, amount) -> amount * targetLevel } ?: emptyMap() else emptyMap()
    fun craftCost(meta: RpgMetaState, id: String): Map<String, Int> = costForLevel(id, 1)
    fun upgradeCost(meta: RpgMetaState, id: String): Map<String, Int> {
        val current = level(meta, id)
        if (current !in 1 until MAX_GEAR_LEVEL) return emptyMap()
        return costForLevel(id, current + 1)
    }

    fun canCraft(meta: RpgMetaState, id: String): Boolean {
        val safe = normalize(meta); val wanted = item(id) ?: return false
        return safe.forgeBuilt && safe.forgeLevel >= wanted.requiredForgeLevel && level(safe, id) == 0 && canAfford(safe, wanted.recipe)
    }
    fun canUpgrade(meta: RpgMetaState, id: String): Boolean {
        val safe = normalize(meta); val wanted = item(id) ?: return false
        return safe.forgeBuilt && safe.forgeLevel >= wanted.requiredForgeLevel && canAfford(safe, upgradeCost(safe, id))
    }
    fun canBrew(meta: RpgMetaState, id: String): Boolean {
        val safe = normalize(meta); val wanted = potion(id) ?: return false
        return safe.alchemyBuilt && safe.alchemyLevel >= wanted.requiredAlchemyLevel && safe.brewedPotionIds.size < MAX_POTIONS && canAfford(safe, wanted.recipe)
    }

    fun craft(meta: RpgMetaState, id: String): RpgMetaState {
        val safe = normalize(meta); val recipe = item(id) ?: return safe
        if (!safe.forgeBuilt || safe.forgeLevel < recipe.requiredForgeLevel || level(safe, id) > 0 || !canAfford(safe, recipe.recipe)) return safe
        val paid = change(safe, recipe.recipe, spending = true)
        val slotAlreadyEquipped = paid.equippedForgeItemIds.any { equipped -> item(equipped)?.let { it.heroClass == recipe.heroClass && it.slot == recipe.slot } == true }
        return paid.copy(craftedForgeItemIds = paid.craftedForgeItemIds + id, forgeItemLevels = paid.forgeItemLevels + (id to 1),
            equippedForgeItemIds = if (slotAlreadyEquipped) paid.equippedForgeItemIds else paid.equippedForgeItemIds + id)
    }

    fun upgrade(meta: RpgMetaState, id: String): RpgMetaState {
        val safe = normalize(meta); val recipe = item(id) ?: return safe; val cost = upgradeCost(safe, id)
        if (!safe.forgeBuilt || safe.forgeLevel < recipe.requiredForgeLevel || !canAfford(safe, cost)) return safe
        return change(safe, cost, spending = true).copy(forgeItemLevels = safe.forgeItemLevels + (id to (level(safe, id) + 1)))
    }

    fun equip(meta: RpgMetaState, id: String): RpgMetaState {
        val safe = normalize(meta); val wanted = item(id) ?: return safe
        if (level(safe, id) == 0) return safe
        val cleared = safe.equippedForgeItemIds.filterNot { equipped -> item(equipped)?.let { it.heroClass == wanted.heroClass && it.slot == wanted.slot } == true }
        return safe.copy(equippedForgeItemIds = if (id in safe.equippedForgeItemIds) cleared else cleared + id)
    }

    fun brew(meta: RpgMetaState, id: String): RpgMetaState {
        val safe = normalize(meta); val recipe = potion(id) ?: return safe
        if (!safe.alchemyBuilt || safe.alchemyLevel < recipe.requiredAlchemyLevel || safe.brewedPotionIds.size >= MAX_POTIONS || !canAfford(safe, recipe.recipe)) return safe
        return change(safe, recipe.recipe, spending = true).copy(brewedPotionIds = safe.brewedPotionIds + id)
    }

    fun preparePotion(meta: RpgMetaState, id: String): RpgMetaState {
        val safe = normalize(meta)
        if (id.isEmpty()) return safe.copy(selectedPotionId = "")
        if (potion(id) == null || id !in safe.brewedPotionIds) return safe
        return safe.copy(selectedPotionId = if (safe.selectedPotionId == id) "" else id)
    }

    fun equipmentBonuses(meta: RpgMetaState): WorkshopBonuses {
        val safe = normalize(meta)
        return safe.equippedForgeItemIds.mapNotNull(::item).filter { it.heroClass == heroClass(safe.activeCombatKit) }
            .fold(WorkshopBonuses()) { total, equipped -> total + equipped.baseBonuses.atLevel(level(safe, equipped.id)) }
    }
    fun potionBonuses(id: String): WorkshopBonuses = potion(id)?.bonuses ?: WorkshopBonuses()
    fun bonuses(meta: RpgMetaState, potionId: String = "") = equipmentBonuses(meta) + potionBonuses(potionId)
    fun runPreparation(meta: RpgMetaState, runId: String) = meta.workshopRunPreparations.firstOrNull { it.runId == runId }
    fun validRunId(runId: String) = runIdPattern.matches(runId)

    fun beginRun(meta: RpgMetaState, runId: String): RpgMetaState {
        if (!validRunId(runId)) return meta
        val safe = normalize(meta)
        if (runPreparation(safe, runId) != null) return safe
        val selected = safe.selectedPotionId
        val snapshot = WorkshopRunPreparation(runId, selected, safe.activeCombatKit, bonuses(safe, selected),
            safe.equippedForgeItemIds.filter { item(it)?.heroClass == heroClass(safe.activeCombatKit) })
        val stock = safe.brewedPotionIds.toMutableList().also { if (selected.isNotEmpty()) it.remove(selected) }
        return safe.copy(brewedPotionIds = stock, selectedPotionId = "",
            workshopRunPreparations = (safe.workshopRunPreparations + snapshot).takeLast(MAX_RUN_PREPARATIONS))
    }

    fun startRun(meta: RpgMetaState, runId: String): RpgMetaState? = if (validRunId(runId)) beginRun(meta, runId) else null

    fun validPreparation(value: WorkshopRunPreparation): Boolean = validRunId(value.runId) &&
        (value.potionId.isEmpty() || potion(value.potionId) != null) && value.gearIds.size <= 2 &&
        value.gearIds.distinct().size == value.gearIds.size &&
        value.gearIds.mapNotNull { item(it)?.slot }.distinct().size == value.gearIds.size && value.gearIds.all { item(it)?.heroClass == heroClass(value.combatKit) } &&
        listOf(value.bonuses.attackBonus, value.bonuses.maxHpBonus, value.bonuses.damageReductionPercent,
            value.bonuses.dodgePercent, value.bonuses.critPercent, value.bonuses.ultimateGainBonus,
            value.bonuses.moveSpeedPercent).all { it in 0..1000 }

    fun addLoot(meta: RpgMetaState, loot: Map<String, Int>): RpgMetaState = change(meta,
        loot.filter { (id, amount) -> id in resourceIds && amount > 0 }, spending = false)
}
