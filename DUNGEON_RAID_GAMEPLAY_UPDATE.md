Dungeon Raid gameplay update

Added to DungeonRaidScreen.kt:
- Enemy intent system: Attack, Heavy Attack, Defend, Cast, Stunned.
- Status effects: Burn, Bleed, Stun.
- Skill-card rewards after each cleared room:
  - Flame Claw: attacks apply Burn.
  - Razor Instinct: crits apply Bleed.
  - Fox Mirage: spirit skill stuns.
  - Counter Stance: defend reflects damage.
  - Existing damage/crit/shield/heal/skill-power cards remain.
- Side-view turn-based battle remains separate from top-down Conquest.

Main changed file:
mobile/src/main/java/com/example/activitypet/phone/DungeonRaidScreen.kt

Notes:
This is a source-level patch. Full Gradle build was not run in this environment.
