# Sighmonk mods

NeoForge mods for the Sighmonk RPG modpack on Minecraft 1.21.1. One module per
mod.

## Mods

| Module             | Mod id             | Version | Purpose                                                       |
| ------------------ | ------------------ | ------- | ------------------------------------------------------------- |
| `sighmonk-core`    | `sighmonk_core`    | 0.2.0   | Shared gameplay glue and the `/sighmonk` admin commands.      |
| `sighmonk-end`     | `sighmonk_end`     | 0.1.6   | Four Dragon Crystal blocks, placeable only on bedrock or obsidian, with full-height coloured beams, coloured particles, epic rarity and a per-colour hint. |
| `sighmonk-summons` | `sighmonk_summons` | 0.14.0  | `/summons` orders for Iron's Spells summons, a radial wheel on V, a roster on Alt+V, per-player settings and a skill-tree summon cap. |
| `sighmonk-spells`  | `sighmonk_spells`  | 0.6.0   | Iron's Spells custom spells plus per-player, per-spell skill upgrades. |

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

The jars land in `<module>/build/libs/<mod_id>-<version>.jar`. `sighmonk-summons`
downloads its pinned dev jars into `sighmonk-summons/libs/` (gitignored) on the
first compile.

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
scripts/launch-pack.ps1   launches the modpack with locally built jars
```

## Contributing

Every change starts as a GitHub issue, happens on an `<issue>-<slug>` branch and
lands through a pull request into `main`; see [AGENTS.md](./AGENTS.md).

## License

All rights reserved; see `mod_license` in each module's `gradle.properties`.
