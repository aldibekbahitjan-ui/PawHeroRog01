@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.example.activitypet.phone

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.activitypet.engine.CombatKit
import com.example.activitypet.engine.AppLanguage
import com.example.activitypet.engine.RpgMetaState
import com.example.activitypet.engine.WorkshopBonuses
import com.example.activitypet.engine.WorkshopClass
import com.example.activitypet.engine.WorkshopGear
import com.example.activitypet.engine.WorkshopRules
import com.example.activitypet.engine.WorkshopSlot

private val WorkshopInk = Color(0xFFF1E6D1)
private val WorkshopMuted = Color(0xFFBDB7CA)
private val WorkshopGold = Color(0xFFEAC37C)
private val WorkshopViolet = Color(0xFFBA99E2)
private val WorkshopGreen = Color(0xFF9CC69D)
private val WorkshopPanel = Color(0xFF30213C)
private val WorkshopNight = Color(0xFF171321)
private val WorkshopMissing = Color(0xFFEEA49C)

/** Building progression stays visible beside the catalogue it unlocks. */
internal data class WorkshopBuildingUi(
    val built: Boolean,
    val level: Int,
    val nextLevel: Int,
    val cost: String,
    val canBuild: Boolean,
    val reason: String,
    val onBuild: () -> Unit,
)

@Composable
internal fun WorkshopForgeScreen(
    meta: RpgMetaState,
    building: WorkshopBuildingUi,
    onBack: () -> Unit,
    onCraft: (String) -> Unit,
    onUpgrade: (String) -> Unit,
    onEquip: (String) -> Unit,
    onSelectClass: (CombatKit) -> Unit,
) {
    BackHandler(onBack = onBack)
    val ru = LocalAppLanguage.current == AppLanguage.RU
    val safe = WorkshopRules.normalize(meta)
    val heroClass = if (safe.activeCombatKit == CombatKit.MAGE_CASTER) WorkshopClass.MAGE else WorkshopClass.WARRIOR
    LazyColumn(
        modifier = workshopScreenModifier().testTag("workshop_forge"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { WorkshopPageHeader(if (ru) "Кузница" else "Forge", if (ru) "Оружие и броня для твоего пути" else "Weapons and armor for your journey", onBack) }
        item { WorkshopBuildingCard(building, ru, if (ru) "Кузница" else "Forge") }
        item { WorkshopLoadout(safe, ru) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkshopClassButton(if (ru) "Воин · 4" else "Warrior · 4", heroClass == WorkshopClass.WARRIOR,
                    Modifier.weight(1f).testTag("workshop_tab_warrior")) { onSelectClass(CombatKit.SPIRIT_DEFAULT) }
                WorkshopClassButton(if (ru) "Маг · 4" else "Mage · 4", heroClass == WorkshopClass.MAGE,
                    Modifier.weight(1f).testTag("workshop_tab_mage")) { onSelectClass(CombatKit.MAGE_CASTER) }
            }
        }
        item {
            Text(if (ru) "У класса два слота: оружие и броня. Усиливаются только надетые вещи; каждый предмет можно улучшить до III уровня."
                else "Each class has a weapon and armor slot. Equipped gear grants bonuses; each item upgrades to level III.",
                color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
        }
        items(WorkshopRules.gear.filter { it.heroClass == heroClass }, key = { it.id }) { item ->
            WorkshopGearCard(safe, item, ru, onCraft, onUpgrade, onEquip)
        }
    }
}

@Composable
internal fun WorkshopAlchemyScreen(
    meta: RpgMetaState,
    building: WorkshopBuildingUi,
    onBack: () -> Unit,
    onBrew: (String) -> Unit,
    onPrepare: (String) -> Unit,
    onGarden: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val ru = LocalAppLanguage.current == AppLanguage.RU
    val safe = WorkshopRules.normalize(meta)
    LazyColumn(
        modifier = workshopScreenModifier().testTag("workshop_alchemy"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { WorkshopPageHeader(if (ru) "Алхимия" else "Alchemy", if (ru) "Из лунного сада — в новый забег" else "From the moon garden into your next run", onBack) }
        item { WorkshopBuildingCard(building, ru, if (ru) "Алхимия" else "Alchemy") }
        item {
            WorkshopCard {
                Text(if (ru) "Пояс зелий" else "Potion belt", color = WorkshopGold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                val selected = WorkshopRules.potions.firstOrNull { it.id == safe.selectedPotionId }
                Text(selected?.let { if (ru) it.titleRu else it.titleEn } ?: if (ru) "Зелье не выбрано" else "No potion selected",
                    modifier = Modifier.testTag("workshop_selected_potion"), color = WorkshopInk, fontSize = 15.sp)
                Text(if (ru) "Выбери одно зелье. Одна бутылочка расходуется при начале нового забега, её усиление действует до конца этого забега в обоих режимах."
                    else "Choose one potion. One bottle is consumed when a new run starts; its buff lasts for that run in either mode.",
                    color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
                if (selected != null) OutlinedButton(onClick = { onPrepare("") }, modifier = Modifier.testTag("workshop_prepare_clear")) {
                    Text(if (ru) "Убрать с пояса" else "Clear belt", color = WorkshopInk)
                }
            }
        }
        item {
            WorkshopCard {
                Text(if (ru) "Растения с грядок" else "Garden herbs", color = WorkshopGreen, fontWeight = FontWeight.Bold)
                Text(if (ru) "Лунолист: ${safe.moonHerb} · Кровоцвет: ${safe.bloodHerb} · Морозник: ${safe.frostHerb}"
                    else "Moonleaf: ${safe.moonHerb} · Bloodroot: ${safe.bloodHerb} · Frostbloom: ${safe.frostHerb}",
                    color = WorkshopInk, fontSize = 12.sp, lineHeight = 18.sp)
                Text(if (ru) "Семена находят в добыче монстров. Посади их в шесть грядок и завершай забеги, чтобы растения созрели."
                    else "Seeds come from monster loot. Plant them in the six beds and complete runs to grow herbs.",
                    color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
                OutlinedButton(onClick = onGarden, modifier = Modifier.fillMaxWidth().testTag("workshop_open_garden")) {
                    Text(if (ru) "Открыть лунный сад" else "Open moon garden", color = WorkshopGreen)
                }
            }
        }
        items(WorkshopRules.potions, key = { it.id }) { potion ->
            val owned = safe.brewedPotionIds.count { it == potion.id }
            val canBrew = WorkshopRules.canBrew(safe, potion.id)
            val selected = safe.selectedPotionId == potion.id
            WorkshopCard(accent = if (selected) WorkshopViolet else WorkshopGold) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WorkshopItemIcon(potion.id, Modifier.size(64.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (ru) potion.titleRu else potion.titleEn,
                            modifier = Modifier.testTag("workshop_potion:${potion.id}"),
                            color = WorkshopInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(if (ru) "На полке: $owned${if (selected) " · На поясе" else ""}" else "In stock: $owned${if (selected) " · Prepared" else ""}",
                            color = if (selected) WorkshopViolet else WorkshopMuted, fontSize = 12.sp)
                    }
                }
                Text(if (ru) potion.descriptionRu else potion.descriptionEn, color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
                Text(workshopBonusText(potion.bonuses, ru), color = WorkshopGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                WorkshopRecipe(safe, potion.recipe, ru)
                if (!canBrew) Text(
                    if (!safe.alchemyBuilt) { if (ru) "Сначала построй алхимию." else "Build Alchemy first." }
                    else if (ru) "Для варки нужны растения по рецепту и подходящий уровень алхимии." else "Brewing needs the recipe herbs and the required Alchemy level.",
                    color = WorkshopMuted, fontSize = 11.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StoryActionButton(text = if (ru) "Сварить" else "Brew",
                        onClick = { onBrew(potion.id) }, enabled = canBrew,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("workshop_brew:${potion.id}"))
                    OutlinedButton(onClick = { onPrepare(if (selected) "" else potion.id) }, enabled = owned > 0 || selected,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("workshop_prepare:${potion.id}")) {
                        Text(if (selected) { if (ru) "Убрать" else "Clear" } else { if (ru) "На пояс" else "Prepare" }, color = if (owned > 0 || selected) WorkshopInk else WorkshopMuted.copy(alpha = .5f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun WorkshopStorageScreen(meta: RpgMetaState, building: WorkshopBuildingUi, capacity: Int, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ru = LocalAppLanguage.current == AppLanguage.RU
    val safe = WorkshopRules.normalize(meta)
    LazyColumn(
        modifier = workshopScreenModifier().testTag("workshop_storage"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { WorkshopPageHeader(if (ru) "Хранилище" else "Storage", if (ru) "Твоя добыча из приключений" else "Your finds from adventures", onBack) }
        item { WorkshopBuildingCard(building, ru, if (ru) "Хранилище" else "Storage") }
        item {
            WorkshopCard {
                Text(if (ru) "11 видов материалов" else "11 material types", color = WorkshopGold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(if (meta.expeditionMaterialsProtected) { if (ru) "Добыча путешествий сохраняется целиком, в том числе после поражения. Все материалы доступны для ремесла." else "Expedition loot is fully retained, including after defeat, and remains available for crafting." } else if (ru) "Вместимость: $capacity каждого материала. Добыча выпадает из поверженных монстров; в survivor её нужно подобрать и закончить забег."
                    else "Capacity: $capacity per material. Defeated monsters drop loot; in survivor, collect it and finish the run.",
                    color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
        items(WorkshopRules.materials, key = { it.id }) { material ->
            WorkshopCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    WorkshopItemIcon(material.id, Modifier.size(52.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (ru) material.titleRu else material.titleEn,
                            modifier = Modifier.testTag("workshop_material:${material.id}"),
                            color = WorkshopInk, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(if (meta.expeditionMaterialsProtected) "${WorkshopRules.count(safe, material.id)}" else "${WorkshopRules.count(safe, material.id)} / $capacity", color = WorkshopGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(if (ru) material.sourceRu else material.sourceEn, color = WorkshopMuted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
        item {
            WorkshopCard {
                Text(if (ru) "Семена и урожай" else "Seeds and harvest", color = WorkshopGreen, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                listOf("moon" to (safe.moonSeeds to safe.moonHerb), "blood" to (safe.bloodSeeds to safe.bloodHerb), "frost" to (safe.frostSeeds to safe.frostHerb)).forEach { (id, stock) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WorkshopItemIcon(id + "Herb", Modifier.size(36.dp))
                        Text("${workshopMaterialName(id + "Herb", ru)} · ${if (ru) "семена" else "seeds"} ${stock.first} · ${if (ru) "урожай" else "herbs"} ${stock.second}",
                            color = WorkshopInk, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            WorkshopCard {
                Text(if (ru) "Зелья на полке" else "Potion shelf", color = WorkshopViolet, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                WorkshopRules.potions.forEach { potion ->
                    Text("${if (ru) potion.titleRu else potion.titleEn}: ${safe.brewedPotionIds.count { it == potion.id }}${if (safe.selectedPotionId == potion.id) { if (ru) " · на поясе" else " · prepared" } else ""}",
                        color = WorkshopInk, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
        item {
            WorkshopCard {
                Text(if (ru) "Выкованное снаряжение" else "Forged equipment", color = WorkshopGold, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                val owned = WorkshopRules.gear.filter { WorkshopRules.level(safe, it.id) > 0 }
                if (owned.isEmpty()) Text(if (ru) "Пока пусто. Рецепты доступны в кузнице." else "Empty for now. Find recipes at the Forge.", color = WorkshopMuted, fontSize = 12.sp)
                owned.forEach { gear ->
                    Text("${if (ru) gear.titleRu else gear.titleEn} · ${WorkshopRules.level(safe, gear.id)}/3${if (gear.id in safe.equippedForgeItemIds) { if (ru) " · надето" else " · equipped" } else ""}",
                        color = WorkshopInk, fontSize = 12.sp, lineHeight = 18.sp)
                }
            }
        }
    }
}

// Parent Scaffold already applies system bars and bottom navigation insets.
// Adding another pair here hid almost 200dp of the scrollable catalogue.
private fun workshopScreenModifier(): Modifier = Modifier.fillMaxSize()
    .background(Brush.verticalGradient(listOf(WorkshopNight, Color(0xFF251A33), WorkshopNight)))
    .semantics { testTagsAsResourceId = true }

@Composable
private fun WorkshopPageHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("workshop_back")) {
            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (LocalAppLanguage.current == AppLanguage.RU) "Вернуться в убежище" else "Back to haven", tint = WorkshopGold)
        }
        Box(Modifier.weight(1f)) { StoryTitle(title = title, subtitle = subtitle) }
    }
}

@Composable
private fun WorkshopBuildingCard(building: WorkshopBuildingUi, ru: Boolean, title: String) {
    WorkshopCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (building.built) "$title · ${if (ru) "ур." else "Lv."} ${building.level}" else if (ru) "$title · не построено" else "$title is not built",
                color = WorkshopGold, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (building.nextLevel <= 7) OutlinedButton(onClick = building.onBuild, enabled = building.canBuild,
                modifier = Modifier.testTag("workshop_building_upgrade")) {
                Text(if (!building.built) { if (ru) "Построить" else "Build" } else { if (ru) "Улучшить" else "Upgrade" }, color = if (building.canBuild) WorkshopGold else WorkshopMuted.copy(alpha = .5f), fontSize = 12.sp)
            }
        }
        Text(if (building.nextLevel > 7) { if (ru) "Максимальный уровень здания" else "Maximum building level" }
            else "${if (ru) "Стоимость" else "Cost"}: ${building.cost}", color = WorkshopMuted, fontSize = 11.sp, lineHeight = 16.sp)
        if (!building.canBuild && building.nextLevel <= 7) Text(building.reason, color = WorkshopMuted, fontSize = 11.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun WorkshopLoadout(meta: RpgMetaState, ru: Boolean) {
    val heroClass = if (meta.activeCombatKit == CombatKit.MAGE_CASTER) WorkshopClass.MAGE else WorkshopClass.WARRIOR
    val equipped = WorkshopRules.gear.filter { it.heroClass == heroClass && it.id in meta.equippedForgeItemIds }
    WorkshopCard(accent = if (heroClass == WorkshopClass.MAGE) WorkshopViolet else WorkshopGold) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (ru) "Твой хранитель" else "Your guardian", color = WorkshopInk,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            Text(if (heroClass == WorkshopClass.MAGE) { if (ru) "МАГ" else "MAGE" } else { if (ru) "ВОИН" else "WARRIOR" },
                color = if (heroClass == WorkshopClass.MAGE) WorkshopViolet else WorkshopGold,
                fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            WorkshopEquipmentSocket(equipped.firstOrNull { it.slot == WorkshopSlot.WEAPON }, meta, ru,
                if (ru) "Оружие" else "Weapon", Modifier.weight(1f))
            MoonFoxArt(Modifier.size(140.dp))
            WorkshopEquipmentSocket(equipped.firstOrNull { it.slot == WorkshopSlot.ARMOR }, meta, ru,
                if (ru) "Броня" else "Armor", Modifier.weight(1f))
        }
        Text(if (ru) "Текущий бонус" else "Current bonus", modifier = Modifier.testTag("workshop_loadout"),
            color = WorkshopGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(if (equipped.isEmpty()) { if (ru) "Снаряжение не надето" else "No gear equipped" }
            else equipped.joinToString(" · ") { "${if (ru) it.titleRu else it.titleEn} ${WorkshopRules.level(meta, it.id)}/3" },
            color = WorkshopInk, fontSize = 13.sp, lineHeight = 18.sp)
        Text(workshopBonusText(WorkshopRules.equipmentBonuses(meta), ru), color = WorkshopGreen, fontSize = 12.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun WorkshopEquipmentSocket(gear: WorkshopGear?, meta: RpgMetaState, ru: Boolean, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        StoryGameSurface(Modifier.size(62.dp)) {
            if (gear != null) WorkshopItemIcon(gear.id, Modifier.align(Alignment.Center).size(52.dp))
            else Text("◇", color = WorkshopMuted.copy(alpha = .6f), fontSize = 26.sp, modifier = Modifier.align(Alignment.Center))
        }
        Text(label, color = WorkshopMuted, fontSize = 11.sp)
        Text(gear?.let { "${if (ru) "ур." else "Lv."} ${WorkshopRules.level(meta, it.id)}" }
            ?: if (ru) "Пусто" else "Empty", color = WorkshopGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WorkshopClassButton(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(
        containerColor = if (selected) WorkshopGold else WorkshopPanel, contentColor = if (selected) WorkshopNight else WorkshopInk),
        border = BorderStroke(1.dp, WorkshopGold.copy(alpha = if (selected) .8f else .25f)), shape = RoundedCornerShape(16.dp)) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun WorkshopGearCard(meta: RpgMetaState, gear: WorkshopGear, ru: Boolean, onCraft: (String) -> Unit, onUpgrade: (String) -> Unit, onEquip: (String) -> Unit) {
    val level = WorkshopRules.level(meta, gear.id)
    val equipped = gear.id in meta.equippedForgeItemIds
    val target = (level + 1).coerceIn(1, 3)
    val recipe = WorkshopRules.costForLevel(gear.id, target)
    val canCraft = WorkshopRules.canCraft(meta, gear.id)
    val canUpgrade = WorkshopRules.canUpgrade(meta, gear.id)
    WorkshopCard(accent = if (equipped) WorkshopGreen else if (gear.heroClass == WorkshopClass.MAGE) WorkshopViolet else WorkshopGold) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WorkshopItemIcon(gear.id, Modifier.size(72.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (ru) gear.titleRu else gear.titleEn, modifier = Modifier.testTag("workshop_gear:${gear.id}"),
                    color = WorkshopInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("${if (gear.slot == WorkshopSlot.WEAPON) { if (ru) "Оружие" else "Weapon" } else { if (ru) "Броня" else "Armor" }} · ${if (level == 0) { if (ru) "Не выковано" else "Not crafted" } else "$level / 3"}${if (equipped) { if (ru) " · Надето" else " · Equipped" } else ""}",
                    color = if (equipped) WorkshopGreen else WorkshopMuted, fontSize = 12.sp, lineHeight = 17.sp)
            }
        }
        Text(if (ru) gear.descriptionRu else gear.descriptionEn, color = WorkshopMuted, fontSize = 12.sp, lineHeight = 18.sp)
        Text(workshopBonusText(gear.baseBonuses.atLevel(level.coerceAtLeast(1)), ru), color = WorkshopGreen, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        if (level < 3) {
            Text(if (level == 0) { if (ru) "Рецепт · уровень I" else "Recipe · level I" }
                else if (ru) "Улучшение до уровня $target" else "Upgrade to level $target", color = WorkshopGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            WorkshopRecipe(meta, recipe, ru)
            if (!(if (level == 0) canCraft else canUpgrade)) Text(
                when {
                    !meta.forgeBuilt -> if (ru) "Сначала построй кузницу." else "Build the Forge first."
                    meta.forgeLevel < gear.requiredForgeLevel -> if (ru) "Нужна кузница ур. ${gear.requiredForgeLevel}." else "Requires Forge Lv. ${gear.requiredForgeLevel}."
                    else -> if (ru) "Собери недостающие материалы или улучши кузницу." else "Collect the missing materials or upgrade the Forge."
                }, color = WorkshopMuted, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (level == 0) StoryActionButton(text = if (ru) "Выковать" else "Craft",
                onClick = { onCraft(gear.id) }, enabled = canCraft,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("workshop_craft:${gear.id}"))
            else if (level < 3) StoryActionButton(text = if (ru) "Улучшить" else "Upgrade",
                onClick = { onUpgrade(gear.id) }, enabled = canUpgrade,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("workshop_upgrade:${gear.id}"))
            else Text(if (ru) "Уровень III · максимум" else "Level III · maximum", color = WorkshopGold, fontSize = 12.sp, modifier = Modifier.weight(1f).align(Alignment.CenterVertically))
            OutlinedButton(onClick = { onEquip(gear.id) }, enabled = level > 0,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("workshop_equip:${gear.id}")) {
                Text(if (equipped) { if (ru) "Снять" else "Unequip" } else { if (ru) "Надеть" else "Equip" }, color = if (level > 0) WorkshopInk else WorkshopMuted.copy(alpha = .5f))
            }
        }
    }
}

@Composable
private fun WorkshopRecipe(meta: RpgMetaState, recipe: Map<String, Int>, ru: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        recipe.forEach { (id, amount) ->
            val owned = WorkshopRules.count(meta, id)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WorkshopItemIcon(id, Modifier.size(26.dp))
                Text(workshopMaterialName(id, ru), color = WorkshopMuted, fontSize = 12.sp,
                    lineHeight = 17.sp, modifier = Modifier.weight(1f))
                Text("$owned / $amount", color = if (owned >= amount) WorkshopInk else WorkshopMissing,
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun workshopMaterialName(id: String, ru: Boolean): String = WorkshopRules.materials.firstOrNull { it.id == id }?.let { if (ru) it.titleRu else it.titleEn } ?: when (id) {
    "moonHerb" -> if (ru) "Лунолист" else "Moonleaf"
    "bloodHerb" -> if (ru) "Кровоцвет" else "Bloodroot"
    "frostHerb" -> if (ru) "Морозник" else "Frostbloom"
    else -> id
}

internal fun workshopBonusText(b: WorkshopBonuses, ru: Boolean): String = listOfNotNull(
    b.attackBonus.takeIf { it != 0 }?.let { "+$it ${if (ru) "урон" else "damage"}" },
    b.maxHpBonus.takeIf { it != 0 }?.let { "+$it HP" },
    b.damageReductionPercent.takeIf { it != 0 }?.let { "−$it% ${if (ru) "получаемый урон" else "damage taken"}" },
    b.dodgePercent.takeIf { it != 0 }?.let { "+$it% ${if (ru) "уклонение" else "dodge"}" },
    b.critPercent.takeIf { it != 0 }?.let { "+$it% ${if (ru) "критический удар" else "critical chance"}" },
    b.ultimateGainBonus.takeIf { it != 0 }?.let { "+$it ${if (ru) "заряд ульты в походе; быстрее способности в порталах" else "ultimate charge in expeditions; faster abilities in portals"}" },
    b.moveSpeedPercent.takeIf { it != 0 }?.let { "+$it% ${if (ru) "скорость в порталах" else "speed in portals"}" },
).joinToString(" · ").ifBlank { if (ru) "Бонусы появятся после экипировки." else "Equip gear to gain bonuses." }

@Composable
private fun WorkshopCard(modifier: Modifier = Modifier, accent: Color = WorkshopGold, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    StoryPanel(modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Box(Modifier.fillMaxWidth().height(2.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = .65f), Color.Transparent))))
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
