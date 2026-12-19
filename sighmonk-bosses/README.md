# sighmonk's Bosses

Four placeholder apocalypse bosses with GeckoLib models, animations and spawn eggs,
plus the four Dragon Crystal blocks and the ritual that brings back the Ender
Dragon Reborn. Each boss mirrors a player archetype and exists so the pack's boss
arenas have something to spawn while the bespoke encounters are written.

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
them; they are admin tools. Each egg ships its own `models/item` entry parented to
`minecraft:item/template_spawn_egg`, so it renders with the vanilla egg shape
tinted with the boss's two spawn-egg colours.

## Dragon Crystals and the ritual

| Block | Colour |
| ----- | ------ |
| `sighmonk_bosses:dragon_crystal_red` | red |
| `sighmonk_bosses:dragon_crystal_green` | green |
| `sighmonk_bosses:dragon_crystal_blue` | blue |
| `sighmonk_bosses:dragon_crystal_purple` | purple |

All four are EPIC, fire resistant and have no collision. Like an end crystal, they
only hold on bedrock or obsidian, in every dimension: aiming at any other block
shows a chat message instead of placing the crystal. A block entity renders the
vanilla end crystal model tinted in its colour, with a beam, rising dust and an
end rod particle. When the ritual points the crystal at a block, the block draws
the vanilla end crystal beam towards it in the crystal's colour instead of the
idle column, so no end crystal entity is spawned for the anchors.

The ritual runs only in the End. Its arena is the 16 block radius around the exit
portal, centred on the portal blocks the world actually has - Better End Island
does not keep the portal at `x=0, z=0`. Place one crystal of each colour on bedrock
or obsidian inside that arena, then stand within 16 blocks of the portal. The
ritual starts on its own once the fourth colour is in place and a player is near
the portal, and only when no dragon is alive: neither the vanilla Ender Dragon nor
the Ender Dragon Reborn.

The sequence follows the vanilla respawn, in the order a player sees it.

1. **Start.** The exit portal stays open and every crystal points its beam at the
   spawn point at `0, 128, 0`, the same first step as vanilla.
2. **Prepare.** Five seconds of dragon growls over the portal, at the vanilla
   ticks (0, 50, 51, 52 and the last five ticks).
3. **Pillars.** One obsidian spike every two seconds: the four crystals swing
   their beams to the spike, then the spike bursts - the blocks around it are
   cleared and it explodes - and only then does the vanilla end spike feature
   rebuild the pillar with its invulnerable crystal on top. Burst first, crystal
   second, so the towers read exactly like the vanilla respawn.
4. **Summon.** The beams turn to the spawn point and hold there for five seconds,
   then `sighmonk_ender_dragon_reborn` forms where they meet and the fight
   starts. Only now does the exit portal close, the four placed crystals are
   consumed, the spike crystals become vulnerable again, everyone within 64 blocks
   of the spawn gets the vanilla `end/respawn_dragon` advancement, and the ritual
   state is cleared.

The ritual is refused, with a chat message and no crystal consumed, when a ritual
is already running, a dragon is alive, four crystals of all colours do not stand in
the arena, no player is within 16 blocks of the portal, or the exit portal cannot
be found. Breaking a placed crystal aborts the ritual: the beams go dark, the spike
crystals become vulnerable again and the remaining placed crystals stay where they
are, so the broken one can simply be replaced. The portal only reopens when the
reborn dragon dies; a server restart clears an interrupted ritual the same way.

### The fight

- **Boss bar.** The dragon draws its own bar, not the Fiw Bosses one. The client
  shows the boss display name (which already carries the tier suffix), the health
  numbers and four segments lined up with the 100 / 75 / 50 / 25 percent phase
  thresholds, with the active phase's name under the bar. The plain Fiw bar is
  hidden on the client for this boss only - identified by its name - so exactly
  one bar is visible during the fight. The bar the Fiw entity still owns keeps
  the two things the vanilla dragon bar has and the custom bar does not: boss
  music and the End fog.
- **Fight start.** Fiw Bosses leaves a freshly spawned boss inert until a player
  interacts with it. The ritual starts the fight the same way a player does, so
  the boss leaves the inert state and its bar becomes visible straight after the
  ritual. Without a player within 96 blocks the boss stays idle.
- **Death.** On death the dragon plays a 200 tick sequence that mirrors vanilla
  `EnderDragon.tickDeath`: the vanilla dragon death sound, a rising trail from the
  death position at the vanilla 0.1 blocks per tick, and the vanilla explosion
  emitter burst over the last second. The model itself cannot climb - the boss
  entity is removed by its own death - so the ascent is drawn with particles. The
  exit portal reopens and the tier goes up when the sequence ends.

### The four class phases

The fight is the vanilla dragon extended with four class phases. Fiw Bosses keeps
ownership of health, protection, loot, variants, death and the boss event that
carries the music and the End fog; the mod replaces the ability list, the hover
movement and the boss bar with an explicit state machine, a per-phase attack table
and a phase-aware bar. Phase 1 is led by melee, phase 2 by the ranger, phase 3 by
the mage and phase 4 by the summoner, but every phase draws at least one attack from
each of the four classes.

| Phase | Starts at | Lead | Stance (radius / height) | Signature | Still present |
| ----- | --------- | ---- | ------------------------ | --------- | ------------- |
| 1 Melee | 100% | melee | 9 / +5 | dive, wing buffet, perch | fireball volley, breath cone, debuff pulse, summons |
| 2 Ranger | 75% | ranger | 22 / +11 | fireball volley, line breath | dive as a punish, breath cone, debuff pulse, summons |
| 3 Mage | 50% | mage | 18 / +12 | hazard zones, blink, debuff pulse | fireball volley, dive, summons |
| 4 Summoner | 25% | summoner | 12 / +8 | summon wave, minion shield, minion drain | dive, fireball volley, hazard zones |

The named class dominates because the attacks of the other three classes start the
phase 120 ticks into cooldown and are weighted lower. A phase change clears the
attack in progress, announces itself in chat, plays the dragon growl and a particle
burst, and shortens every cooldown by 60 ticks.

| Attack | Class | Damage | Telegraph | How it is dodged |
| ------ | ----- | ------ | --------- | ---------------- |
| Dive | melee | 14 | 25 ticks of roar and an end rod line to the target point | move after the roar: the charge flies at the point captured when the telegraph ended |
| Wing buffet | melee | 8 + knockback | 10 ticks of a growing sweep ring | leave the 9 block radius |
| Perch | melee | 7 per 20 ticks | flight to the centre island, then a sweep every second | leave the 10 block radius around the perch |
| Fireball volley | ranger | vanilla dragon fireball | 12-15 ticks of aim line, then one fireball every 12-20 ticks | keep moving: each shot leads the current position and leaves a breath cloud |
| Line breath | ranger | 8 | 25 ticks of ground markers along a lane | step out of the lane; the lane is fixed when the telegraph ends and the breath clouds persist for 100 ticks |
| Breath cone | dragon | vanilla breath cloud | 20 ticks along the cone | leave the cone; it tracks until the stream ends |
| Hazard zones | mage | vanilla breath cloud + slowness | 45 ticks of growing circles on the ground | leave every circle before it erupts; the zones then stay for 120 ticks |
| Blink | mage | none | 12 ticks of portal particles | no damage; it repositions the dragon to a spike top or behind the target |
| Debuff pulse | mage | 3 + darkness, slowness, weakness | 20 ticks of an expanding ink ring | leave the radius before the ring closes |
| Summon wave | summoner | minions | 20 ticks of an enchant ring | clear the minions, they are the phase's resource |
| Minion shield | summoner | 50% damage reduction | 10 ticks | kill the minions: below two alive the shield drops |
| Minion drain | summoner | heals 12 per living minion | 25 ticks of end rod beams from the minions | kill the minions to shrink the heal |

Ranger and mage differ mechanically, not cosmetically: ranger attacks are lanes and
projectiles that travel, so the answer is movement off the line; mage attacks are
circles anchored to the ground that force the player out of a region and then keep
denying it.

### Attack table

The table lives in `data/sighmonk_bosses/dragon_phases.json` inside the jar. A pack
can override it at `config/sighmonk_bosses/dragon_phases.json`; a broken override is
logged and the bundled table is used instead. Each phase needs `id`, `startsAt`
(health fraction where the phase begins), `lead`, `stance` and `attacks`; each attack
needs `id`, `type` and `cooldownTicks`, and may set `weight`, `telegraphTicks`,
`durationTicks`, `damage`, `radius`, `speed` and a free-form `params` object for the
attack specific knobs (`count`, `spread`, `length`, `entities`, `healPerMinion`, ...).
Damage does not scale with health; it scales with the Fiw variant tier as
`1 + 0.08 * (tier - 1)`.

The fight reuses the vanilla pieces where they exist: the vanilla
`AreaEffectCloud` with `ParticleTypes.DRAGON_BREATH` and the instant harm effect for
every breath effect, the vanilla `DragonFireball` for the ranger volley, the vanilla
charge target-location model for the dive, the vanilla perch-and-sweep model for the
perch, and the whole ritual and death sequence from #163/#164 unchanged. The flight
itself is reimplemented because the reborn dragon is a Fiw Bosses entity, not an
`EnderDragon`, so the vanilla phase instances cannot drive it.


## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| GeckoLib | 4.9.6 or newer | Required for the models and animations. |
| Fiw Bosses | any | Optional; the ritual needs its `sighmonk_ender_dragon_reborn` definition. |

There is no command or keybind. The only configuration is the optional
`config/sighmonk_bosses/dragon_phases.json` phase table described above.

## Known limits

- Placeholder content: the four apocalypse bosses still have no boss bar, phases or
  custom loot table. The reborn dragon now has phases and its own phase bar (see
  above), but its loot remains Fiw Bosses owned.
- The dragon phases have only been exercised in a game test that loads the table;
  the fight itself has not been played end to end in a real End arena.
- No model is bundled. The visual upgrade is Magex's Better Ender Dragon resource
  pack, which needs Entity Model Features and Entity Texture Features; the pack does
  not ship them yet (pack issue #304). Until then the dragon renders as the vanilla
  dragon through Fiw's `renderEntity`.
- The four apocalypse bosses have no summoning ritual of their own; the Dragon
  Crystal ritual belongs to the pack's final boss.
- The models and animations are the shipped placeholders, not final art.
- The bosses have no biome spawn rules, so nothing spawns them naturally.

## Install

Drop `sighmonk_bosses-<version>.jar` into the instance's `mods/` folder, next to
GeckoLib, with Fiw Bosses for the ritual. See
[Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-bosses:build
```

## Content Disclosures

- **AI-generated or assisted code:** Parts of the code were written with the
  help of generative AI.
- **Icons and images:** The icons are SVGs made by hand and pixelated
  algorithmically. No generative AI was used to generate these icons or any
  other images.

## Licence

All rights reserved; [LICENSE](../LICENSE)
has the full text and the permission to ship the jar in the Sighmonk modpack.
