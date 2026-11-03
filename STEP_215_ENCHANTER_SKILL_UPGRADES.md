# Step 215 — Enchanter Skill Upgrades

Base archive: `activitypet_step_214_alchemy_potion_run_effects.zip`

## Added

- Enchanter Tower now has a real permanent rune upgrade system instead of placeholders.
- Added persistent `enchantedSkillIds` to `RpgMetaState`.
- Added repository/viewmodel action `enchantSkillUpgrade(upgradeId)`.
- Added Enchanter craftable upgrades:
  - Spirit Skill Echo
  - Flame Rune Amplifier
  - Frost Rune Binding
  - Focus Channel
  - Arcane Overload
- Upgrade cards show level requirement, cost, active/locked state, and missing materials.
- Run Preparation now shows Enchanter Runes in the loadout preview.
- Player power now includes active enchantments.
- Rift Run now applies enchantment effects:
  - Spirit Skill Echo improves default Spirit skill damage.
  - Flame Rune Amplifier improves Mage flame combo damage.
  - Frost Rune Binding improves Mage frost damage/control duration.
  - Focus Channel reduces skill cooldowns and stacks with Focus Potion.
  - Arcane Overload improves Mage finishers and default skill bursts.
- HUD can show active rune enchantments when potion status is not taking priority.

## Not changed

- Village background and asset art.
- Map selection layout.
- Core run flow from Step 212/213/214.

## Checks

- Gradle build was not run: archive has no `gradlew`, only `gradle-wrapper.properties`, and system `gradle` is unavailable.
- Static checks performed:
  - Kotlin bracket/brace/parenthesis balance for modified files.
  - Verified new callbacks are wired from UI → ViewModel → Repository.
  - Verified `SpiritRunView` receives `meta.enchantedSkillIds`.
