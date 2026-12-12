# Sighmonk Bosses

Four placeholder apocalypse bosses with GeckoLib models, animations and spawn eggs.
Each one mirrors a player archetype and exists so the pack's boss arenas have
something to spawn while the bespoke encounters are written.

## Bosses

| Boss | Entity id | Role | Health | Attack | Armour | Speed | Behaviour |
| ---- | --------- | ---- | ------ | ------ | ------ | ----- | --------- |
| Green Boss | `sighmonk_bosses:green_boss` | Melee brute | 220 | 14 | 10 | 0.27 | Slow melee, 0.8 knockback resistance, hunts players within 32 blocks. |
| Blue Boss | `sighmonk_bosses:blue_boss` | Ranger | 160 | 8 | 4 | 0.30 | Kites and fires arrows every 2 s for 6 base damage. |
| Red Boss | `sighmonk_bosses:red_boss` | Mage | 150 | 10 | 2 | 0.24 | Keeps its distance and lobs small fireballs every 3 s. |
| Purple Boss | `sighmonk_bosses:purple_boss` | Summoner | 180 | 8 | 5 | 0.25 | Melee, and raises two zombies every 10 s when its target is within 20 blocks. |

All four are hostile monsters that drown, use doors like any monster and are
persistent, so they do not despawn. They have no natural spawn placement: the only
ways to get one are the spawn eggs, `/summon` or the pack's boss commands.

## Models and animations

Every boss ships a GeckoLib model under `geo/entity/<id>.geo.json` and an animation
file under `animations/entity/<id>.animation.json`. The entity plays `idle` when
standing and `walk` while moving, and triggers a one-shot `attack` clip on a melee
hit, a ranged attack or a summon. The colour in the id matches the pack's map
(red mage, green melee, blue ranger, purple summoner).

## Spawn eggs

| Item | Boss |
| ---- | ---- |
| `sighmonk_bosses:green_boss_spawn_egg` | Green Boss |
| `sighmonk_bosses:blue_boss_spawn_egg` | Blue Boss |
| `sighmonk_bosses:red_boss_spawn_egg` | Red Boss |
| `sighmonk_bosses:purple_boss_spawn_egg` | Purple Boss |

The eggs are COMMON and live in the Spawn Eggs creative tab. The pack never drops
them; they are admin tools.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| GeckoLib | 4.9.6 or newer | Required for the models and animations. |

There is no config file, command or keybind.

## Known limits

- Placeholder content: no boss bar, no phases, no custom loot table and no
  summoning ritual of their own.
- The models and animations are the shipped placeholders, not final art.
- The bosses have no biome spawn rules, so nothing spawns them naturally.

## Install

Drop `sighmonk_bosses-<version>.jar` into the instance's `mods/` folder, next to
GeckoLib. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-bosses:build
```

## Licence

All rights reserved.
