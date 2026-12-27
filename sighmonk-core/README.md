# Sighmonk Core

Shared gameplay glue for the Sighmonk RPG modpack. This module owns the
`/sighmonk` admin commands, because the pack cannot express them as data.

## Commands

All subcommands require permission level 2, the same level as `puffish_skills`
and `curios`. `player` defaults to the source player.

| Command | Effect |
| ------- | ------ |
| `/sighmonk selfcheck` | Prints one line with the mod version, loaded Pufferfish skill ids and the Fiw Bosses/Heracles data state for RCON assertions. |
| `/sighmonk resetTree [player]` | Resets every Pufferfish category and removes the Curios slot modifiers the skill tree granted. |
| `/sighmonk curios slot <slot> [player] [amount]` | Grants (or with a negative amount shrinks) a Curios slot for a player. Defaults to `1`. |

`/sighmonk selfcheck` is the headless smoke check. It reports `version=`,
`skills=`/`skill_ids=`, `bosses=`/`fiw_bosses=`, `quests=`/`heracles=` and
`result=ok|invalid`; missing pack data is reported as `missing` or `empty(0)`,
while unreadable or malformed JSON is `invalid(x/y)` and makes `result=invalid`.
Detecting the boss/quest data only reads `config/fiw_bosses/bosses` and
`config/heracles/quests`, so it works without either optional mod installed.

`/sighmonk resetTree` calls `Category.resetSkills` for each category reported by
`SkillsAPI.streamCategories()`, so a category added to the pack is reset without a
mod change. It then removes every Curios slot modifier whose id is
`sighmonk:tree/<slot>`; slots and attributes granted by anything else stay
untouched.

`/sighmonk curios slot` writes the stable modifier id `sighmonk:tree/<slot>` and
removes any previous value under that id first. Re-running the same reward is
therefore a no-op instead of stacking slots, and a different amount replaces the
old grant. Slot ids are validated against the target player's known slots;
`curios:charm` and `charm` are both accepted. An amount of `0` is refused.

## Pack integration

Grant a slot from a skill reward with a command reward:

```json
{
  "type": "puffish_skills:command",
  "data": { "command": "sighmonk curios slot charm @s 1" }
}
```

Pufferfish runs reward commands at permission level 2, so the check passes.

Categories shipped by the pack at the time of writing, all reset by
`/sighmonk resetTree`:

```text
base, dragon, melee, ranger, summoner, arcanist,
melee_skirmisher, melee_juggernaut,
ranger_gunner, ranger_marksman,
summoner_fighter, summoner_artillery,
arcanist_spellslinger, arcanist_archmage
```

The command does not use this list; it is reset from whatever Pufferfish reports.

## Skills screen

When Pufferfish's Skills is installed, opening a category for the first time fits the whole
tree to the window (Pufferfish 0.19.2 otherwise opens at 100% zoom and clips wide trees).
After that first fit the view is left alone, so manual zoom, pan and point allocation keep
whatever the player set.

## Known limits

- Each subcommand needs its mod: `/sighmonk resetTree` fails with a message when
  Pufferfish's Skills is missing, `/sighmonk curios slot` when Curios is missing.
- Only the modifier id `sighmonk:tree/<slot>` is owned by the mod; slots granted
  by a datapack, another mod or an admin are never touched.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Pufferfish's Skills | 0.19.2 or newer | Optional; needed for `/sighmonk resetTree`. |
| Curios | 9 or newer | Optional; needed for `/sighmonk curios slot`. |

The mod compiles against pinned jars downloaded into `sighmonk-core/libs/`
(gitignored) and only touches either API when the mod is loaded; a missing mod
makes the command report it instead of crashing.

## Install

Drop `sighmonk_core-<version>.jar` into the instance's `mods/` folder. See
[Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Content Disclosures

- **AI-generated or assisted code:** Parts of the code were written with the
  help of generative AI.
- **Icons and images:** The icons are SVGs made by hand and pixelated
  algorithmically. No generative AI was used to generate these icons or any
  other images.

## Licence

All rights reserved; [LICENSE](../LICENSE)
has the full text and the permission to ship the jar in the Sighmonk modpack.
