# Hotfix 28 — Forge combat effects

Implemented the five crafted Forge modifiers as auto-applied run bonuses:

- Boss Hunter Charm: +25% damage against true bosses.
- Iron Fang Ring: +10% to all standard hero damage.
- Guardian Plate: -10% incoming damage, including direct poison, bleed and Banshi choke ticks.
- Champion Mark: +15% damage against Champion units, including Fallen Boss champions.
- Warden Breaker: +20% damage against Grave Warden and Fallen Grave Warden.

Conditional modifiers multiply together when more than one item applies. Scripted counter damage based on a boss maximum HP remains fixed and is not amplified by Forge gear.
