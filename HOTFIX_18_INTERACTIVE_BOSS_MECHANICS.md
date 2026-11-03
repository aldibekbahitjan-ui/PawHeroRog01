# PawHero — Hotfix 18: Interactive Boss Mechanics

## Scope

This source update is based on **Hotfix 17 — Building Screens Unified Style** and preserves the existing lobby, buildings, RPG economy, Health Connect, CameraX, Gemini, navigation, potions and enchantments.

The combat update is integrated into the existing `SpiritSurvivorScreen.kt` simulation loop. It does not create a second combat engine or duplicate the existing projectile, area-effect, damage, status or enemy systems.

## Swamp Matriarch

- Nightmare fire elite AoE can hit the Matriarch: **10% max HP damage** and **1 second stun**.
- Staying inside the binding radius for **5 seconds** roots the player.
- The root ends after **1.5 seconds** or after receiving damage equal to **8% max HP**.
- The binding radius increases from stage two.
- Swamp Bloom leaves permanent corrupted zones until the boss dies; zones slow the player by **30%**.
- The existing radial projectile skill applies persistent poison for **2% player max HP per second**.
- Holy Fountain clears the persistent poison.

## Rat Lord

- Every third successful Plague Swarm cast creates exactly one **Broken Order Scout**.
- The special scout has **5x max HP**, a red moving marker and an emphasized health bar.
- Rat Lord uses a provisional **20% base damage resistance** so the Broken Order vulnerability window has a measurable effect.
- Kill within **15 seconds**: Rat Lord is stunned for **3 seconds** and its resistance becomes **0% for 20 seconds**.
- Scout survives 15 seconds: it becomes normal and Rat Lord heals by its remaining HP.
- Every summoned scout has an independent attack counter.
- Every third scout attack is critical and applies **3% player max HP per second poison for 3 seconds**; poison refreshes and does not stack.
- Royal Command is replaced with an eight-zone escape-ring trap with real gaps. Contact stuns for **2 seconds**.
- From stage two, active trap zones additionally deal a provisional **1.25% player max HP per second** for balance testing.
- Verminous Scepter is replaced with homing orbs: one in stage one, two from stage two; second orb delay **1.5 seconds**, tracking life **5 seconds**, cooldown **15 seconds**.
- Rat Lord contact roots for **1 second**, with a **15-second internal cooldown**.

## Moonfang Hunter

- Moon Pounce predicts a fixed landing point ahead of the player's current/last movement direction.
- Cooldown is **8 seconds** on every stage.
- Pounce hit is critical.
- Pounce intersection with existing Thorns stuns Moonfang for **1 second** and applies **3% boss max HP per second bleed for 3 seconds**.
- Fang Dash is replaced with a tracking line slash: tracks for **1 second**, locks, then gives **0.3 seconds** to dodge.
- Slash hit applies **2% player max HP per second bleed for 3 seconds** and **80% slow for 0.5 seconds**.
- Wolf Shades is removed.
- Hunter's Mark AoE stuns for **0.5 seconds**, marks for **3 seconds**, and has a **7-second cooldown**.
- One critical hit during one mark triggers Wolf Howl only once.
- Wolf Howl gives all living non-boss enemies **+40% move speed** for a provisional **6 seconds**.

## Safety and cleanup

- Percentage damage always uses the maximum HP of the affected entity.
- Poison and bleed refresh instead of stacking uncontrollably.
- Boss-owned projectiles, telegraphs, line attacks and persistent zones are removed on boss death.
- Run termination clears all added statuses and effects.
- Trap entry stun uses transition detection to prevent repeated per-frame stun.
- One Plague Swarm cast cannot create more than one special scout.
- A dead special scout cannot heal Rat Lord.
- One Hunter's Mark cannot trigger Wolf Howl more than once.

## PawHero Test Lab support

The shared source includes an optional Test Lab mode. In the Test Lab build it:

- skips onboarding;
- opens the RPG tab;
- grants maximum building levels, resources, equipment, potions and enchantments;
- unlocks Hunter progression;
- starts the boss chain with Swamp Matriarch;
- provides `KILL`, `NEXT`, `HEAL`, `GOD ON/OFF`, and `RESTART CHAIN` controls;
- automatically advances through Swamp Matriarch, Rat Lord, Moonfang Hunter, Grave Warden, Banshi and Rune Lich.

## Validation performed

- Kotlin files modified by this update passed Kotlin PSI syntax parsing.
- No new Android resource IDs were introduced.
- XML manifests are checked during packaging.
- ZIP integrity is checked after packaging.

A complete Gradle/APK build is not included in this validation because the supplied source archive does not contain `gradle-wrapper.jar`, and the execution environment does not include an Android SDK.
