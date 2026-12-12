# Sighmonk mods

NeoForge mods for the Sighmonk RPG modpack on Minecraft 1.21.1. One module per
mod.

## Mods

| Module             | Mod id             | Version | Purpose                                                       |
| ------------------ | ------------------ | ------- | ------------------------------------------------------------- |
| `sighmonk-core`    | `sighmonk_core`    | 0.2.0   | Shared gameplay glue and the `/sighmonk` admin commands.      |
| `sighmonk-end`     | `sighmonk_end`     | 0.1.6   | Four Dragon Crystal blocks, placeable only on bedrock or obsidian, with full-height coloured beams, coloured particles, epic rarity and a per-colour hint. |
| `sighmonk-summons` | `sighmonk_summons` | 0.15.0  | `/summons` orders for Iron's Spells summons, a radial wheel on V, a roster on Alt+V, per-player settings and a skill-tree summon cap. |
| `sighmonk-spells`  | `sighmonk_spells`  | 0.7.0   | Iron's Spells custom spells, per-player, per-spell skill upgrades and skill-node spell unlocks. |
| `sighmonk-bosses`  | `sighmonk_bosses`  | 0.1.0   | Four placeholder apocalypse bosses (melee, ranger, mage, summoner) with GeckoLib models, animations and spawn eggs. |
| `sighmonk-tokens`  | `sighmonk_tokens`  | 0.3.0   | `skill_token` and `dragon_token` items that spend Pufferfish Skills points into one eligible tree through a scrolling menu. |

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.268, Java 21.
- `sighmonk-end` has no runtime dependencies beyond NeoForge.
- `sighmonk-core` treats Pufferfish's Skills and Curios as optional: the
  `/sighmonk` commands report a missing mod instead of crashing. See
  [sighmonk-core/README.md](./sighmonk-core/README.md).
- `sighmonk-summons` needs Iron's Spellbooks, Iron's Lib, GeckoLib, Curios and
  Player Animation Lib at runtime. The modpack provides them; the build pins the
  exact jars it compiles against.
- `sighmonk-spells` needs Iron's Spellbooks and its own build pins the same
  runtime jars. Pufferfish's Skills is optional; when it is installed the mod
  also registers the `sighmonk:spell_upgrade` reward (see below).
- `sighmonk-bosses` needs GeckoLib 4.9.6 or newer at runtime; the build pins the
  exact jar it compiles against.
- `sighmonk-tokens` needs Pufferfish's Skills 0.19.2 or newer at runtime; the
  build pins the exact jar it compiles against. Its menu reads
  `config/sighmonk_tokens.json` for `always_listed` and `hidden` category ids, the
  `dragon_token_listed` categories a `dragon_token` alone can reach (default
  `puffish_skills:dragon`) and the `tag_templates` that gate class and subclass
  rows (`%s` is the category path, defaulting to `sighmonk_class_%s` and
  `sighmonk_tree_%s`). A `dragon_token` is refused for every other category and a
  `skill_token` for every listed one; `hidden` wins for both. A shapeless recipe
  turns one `dragon_token` into one `skill_token`, never the other way around.

## Install

Download the jars from the [latest release](../../releases/latest) and put them
in the instance's `mods/` folder.

## Build

```powershell
.\gradlew.bat build
```

```bash
./gradlew build
```

The jars land in `<module>/build/libs/<mod_id>-<version>.jar`. Modules with
pinned runtime dependencies download their dev jars into `<module>/libs/`
(gitignored) on the first compile.

## Run the development game

```powershell
.\gradlew.bat :sighmonk-summons:runClient
```

That run loads every module (`sighmonk_core`, `sighmonk_end`, `sighmonk_summons`,
`sighmonk_spells`) at once, because the summons project registers the other source
sets in its `mods` block. The other modules keep their own runs for isolated
testing, e.g. `.\gradlew.bat :sighmonk-end:runClient` loads only the Dragon
Crystals mod.

The first run downloads the Minecraft assets and the pinned dev mods. To skip the
main menu, `runClientWorld` quick-plays the `New World` dev world (create it once
in `sighmonk-summons/run/saves`):

```powershell
.\gradlew.bat :sighmonk-summons:runClientWorld
```

Run the GameTests without a client:

```powershell
.\gradlew.bat :sighmonk-summons:runGameTestServer
```

## Spell upgrade rewards

`sighmonk-spells` registers the Pufferfish Skills reward `sighmonk:spell_upgrade`. One node
improves one spell for the player who unlocked it; other players, mobs and summons keep the base
values.

```json
{
  "type": "sighmonk:spell_upgrade",
  "data": {
    "spell": "irons_spellbooks:burning_dash",
    "stat": "cooldown",
    "value": -0.15,
    "operation": "multiply_total"
  }
}
```

| `stat`      | `addition` unit | Clamp                                      |
| ----------- | --------------- | ------------------------------------------ |
| `cooldown`  | seconds         | at least 5 ticks                           |
| `cast_time` | seconds         | at least 1 tick for a non-instant cast     |
| `mana`      | mana points     | at least 0                                 |
| `power`     | power points    | at least 0                                 |

`operation` is either `addition` or `multiply_total`. Additions are summed first, then every
`multiply_total` is applied, so the result is `(base + additions) * (1 + each value)`. The value is
multiplied by the number of unlocked ranks: a two-rank node with `-0.15` gives `-30%`.

Unknown spells, stats or operations fail the Pufferfish Skills config load with an error that names
the file and the offending key; they are never skipped silently. `level`, `range`, `radius` and
`duration` are rejected because Iron's Spells only exposes them as spell constants. Locking a node
or respeccing removes exactly that reward's modifiers. The values are stored in a player attachment
that is synced to the owner and copied on death, so scroll, spell wheel and inscription table
tooltips show the modified numbers and a relog or death keeps them.

## Spell unlock rewards

`sighmonk-spells` can require a spell to be learned per player, exactly like the eldritch school.
List it in the common config and unlock it from a skill node:

```toml
gated_spells = ["irons_spellbooks:fireball"]
```

```json
{
  "type": "sighmonk:spell_unlock",
  "data": {
    "spell": "irons_spellbooks:fireball"
  }
}
```

A locked spell cannot be cast from a scroll, spellbook, staff or magic sword, and the Scroll Forge
refuses to craft it, because the mod marks it as requiring learning and Iron's Spells already
enforces that everywhere. Unlocks are per player and per spell: the player attachment records which
reward granted which spell, so a respec forgets only the spells whose nodes were lost and re-picking
a node restores access without a second unlock. The learned set is rebuilt from Pufferfish's saved
tree state on login, so a node removed while the player was offline is honoured too.

Loot is not filtered. A scroll or spellbook of a gated spell still drops but stays inert until the
player unlocks the spell; gating `allow_looting` would make the spell unobtainable from loot
entirely, which the pack does not need.

`/learnSpell learn <id>` still works for admins. `/sighmonk-spells unlocks list [player]`,
`/sighmonk-spells unlocks grant <player> <spell>` and `/sighmonk-spells unlocks revoke <player> <spell>`
exist for debugging and migrations; a manual revoke of a spell that a taken node still grants is
re-applied on the next reward update.

## Item rarity

Every item these modules register takes its name colour from one tier list,
[docs/item-tiers.md](./docs/item-tiers.md). A tier describes when the pack hands
the item over, not its stats: the skill and dragon tokens and the control bracelet
are `RARE`, the signature grimoires and Dragon Crystals are the only `EPIC` items,
and the boss spawn eggs stay `COMMON` admin tools. Each module keeps its
rarities as constants in the file that registers the items, so no lang file
carries a `§` code and no new item invents a colour.

## Releases

`.github/workflows/release.yml` publishes a release on every push to `main`:

- the version is `release_version` from the root `gradle.properties`,
- the tag is `v<release_version>` and every module jar is attached,
- an existing tag is skipped, so ordinary pushes to `main` stay green.

To cut a release, bump `mod_version` in the changed module and `release_version`
in the root `gradle.properties`, then merge to `main`. Every pull request is built
by `.github/workflows/ci.yml`.

## Layout

```
gradle.properties         shared Minecraft / NeoForge / Parchment versions,
                          release_version for the GitHub release
settings.gradle           module list
sighmonk-core/            shared glue mod
sighmonk-end/             Dragon Crystal blocks and beams
sighmonk-summons/         summon orders and the radial order wheel
sighmonk-spells/          Iron's Spells custom spells and spell upgrade rewards
sighmonk-bosses/          placeholder apocalypse bosses, models and animations
sighmonk-tokens/          skill token item and its allocation menu
docs/item-tiers.md        the rarity tier list every item is audited against
scripts/launch-pack.ps1   launches the modpack with locally built jars
```

## Contributing

Every change starts as a GitHub issue, happens on an `<issue>-<slug>` branch and
lands through a pull request into `main`; see [AGENTS.md](./AGENTS.md).

## License

All rights reserved; see `mod_license` in each module's `gradle.properties`.
