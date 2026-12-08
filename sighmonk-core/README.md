# Sighmonk Core

Shared gameplay glue for the Sighmonk RPG modpack. This module owns the
`/sighmonk` admin commands, because the pack cannot express them as data.

## Commands

Both subcommands require permission level 2, the same level as `puffish_skills`
and `curios`. `player` defaults to the source player.

| Command | Effect |
| ------- | ------ |
| `/sighmonk resetTree [player]` | Resets every Pufferfish category and removes the Curios slot modifiers the skill tree granted. |
| `/sighmonk curios slot <slot> [player] [amount]` | Grants (or with a negative amount shrinks) a Curios slot for a player. Defaults to `1`. |

`/sighmonk resetTree` calls `Category.resetSkills` for each category reported by
`SkillsAPI.streamCategories()`, so a category added to the pack is reset without a
mod change. It then removes every Curios slot modifier whose id is
`sighmonk:tree/<slot>`; slots and attributes granted by anything else stay
untouched.

`/sighmonk curios slot` writes the stable modifier id `sighmonk:tree/<slot>` and
removes any previous value under that id first. Re-running the same reward is
therefore a no-op instead of stacking slots, and a different amount replaces the
old grant. Slot ids are validated against the target player's known slots;
`curios:charm` and `charm` are both accepted.

## Pack integration

Grant a slot from a skill reward with a command reward:

```json
{
  "type": "puffish_skills:command",
  "data": { "command": "sighmonk curios slot charm @s 1" }
}
```

Pufferfish runs reward commands at permission level 2, so the check passes.

Categories shipped by the pack, all reset by `/sighmonk resetTree`:

```
base, melee, ranger, summoner,
melee_skirmisher, melee_juggernaut,
ranger_gunner, ranger_spellshot,
summoner_fighter, summoner_artillery
```

## Dependencies

Pufferfish's Skills and Curios are optional. The mod compiles against pinned jars
downloaded into `sighmonk-core/libs/` (gitignored) and only touches either API
when the mod is loaded; a missing mod makes the command report it instead of
crashing.
