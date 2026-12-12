# Sighmonk mods

NeoForge mods for the Sighmonk RPG modpack on Minecraft 1.21.1. One module per
mod, one README per mod.

## Mods

| Module | Mod id | Version | Purpose |
| ------ | ------ | ------- | ------- |
| [sighmonk-core](./sighmonk-core/README.md) | `sighmonk_core` | 0.2.0 | Shared gameplay glue and the `/sighmonk` admin commands. |
| [sighmonk-end](./sighmonk-end/README.md) | `sighmonk_end` | 0.2.0 | Four Dragon Crystal blocks and the ritual that summons the Ender Dragon Reborn. |
| [sighmonk-summons](./sighmonk-summons/README.md) | `sighmonk_summons` | 0.15.0 | `/summons` orders for Iron's Spells summons, a radial wheel on V, a roster on Alt+V, per-player settings and a summon cap. |
| [sighmonk-spells](./sighmonk-spells/README.md) | `sighmonk_spells` | 0.7.0 | Nine summon and ranged-weapon spells, per-spell skill upgrades and skill-node spell unlocks. |
| [sighmonk-gear](./sighmonk-gear/README.md) | `sighmonk_gear` | 0.1.0 | Eight signature class grimoires with a small attribute bonus each. |
| [sighmonk-bosses](./sighmonk-bosses/README.md) | `sighmonk_bosses` | 0.1.0 | Four placeholder apocalypse bosses with GeckoLib models, animations and spawn eggs. |
| [sighmonk-tokens](./sighmonk-tokens/README.md) | `sighmonk_tokens` | 0.3.0 | `skill_token` and `dragon_token` items that spend Pufferfish Skills points into one tree. |
| [sighmonk-advancements](./sighmonk-advancements/README.md) | `sighmonk_advancements` | 0.1.0 | Clickable advancement announcements and a screen that focuses the last earned advancement. |

Each module README carries that mod's features, dependencies with versions,
keybinds, commands and config keys, and is the source the store description is
trimmed from.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.268, Java 21.
- `sighmonk-core` treats Pufferfish's Skills and Curios as optional.
- `sighmonk-end` has no hard runtime dependencies; its ritual needs Fiw Bosses
  with the `sighmonk_ender_dragon_reborn` definition.
- `sighmonk-summons` needs Iron's Spellbooks; Curios is optional.
- `sighmonk-spells` needs Iron's Spellbooks; Pufferfish's Skills, Iron's Artifice
  and Apothic Attributes are optional.
- `sighmonk-gear` needs Iron's Spellbooks and Curios; Iron's Artifice and Apothic
  Attributes are optional.
- `sighmonk-bosses` needs GeckoLib 4.9.6 or newer.
- `sighmonk-tokens` needs Pufferfish's Skills 0.19.2 or newer.
- `sighmonk-advancements` has no hard dependencies; it must be installed on the server
  and the client of a pack that wants clickable advancements.

## Install

Download the jars from the [latest release](https://github.com/sighmonk/sighmonk-mods/releases/latest)
and put them in the instance's `mods/` folder with each mod's own dependencies
from the table above. Every module jar is attached to the release.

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

That run loads `sighmonk_core`, `sighmonk_end`, `sighmonk_summons` and
`sighmonk_spells` at once, because the summons project registers those source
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
sighmonk-end/             Dragon Crystals and the reborn ritual
sighmonk-summons/         summon orders and the radial order wheel
sighmonk-spells/          Iron's Spells spells, spell upgrades and spell unlocks
sighmonk-gear/            signature class grimoires
sighmonk-bosses/          placeholder apocalypse bosses, models and animations
sighmonk-tokens/          skill token item and its allocation menu
sighmonk-advancements/    clickable advancement announcements and screen focus
docs/item-tiers.md        the rarity tier list every item is audited against
docs/third-party.md       code derived from third-party mods, with licences
scripts/launch-pack.ps1   launches the modpack with locally built jars
```

## Contributing

Every change starts as a GitHub issue, happens on an `<issue>-<slug>` branch and
lands through a pull request into `main`; see [AGENTS.md](./AGENTS.md).

## License

Each module states its own licence in `mod_license` in its `gradle.properties`; the
modules are all rights reserved except `sighmonk-advancements`, which is MIT and keeps its
upstream notice. Code derived from third-party mods is listed in
[docs/third-party.md](./docs/third-party.md).
