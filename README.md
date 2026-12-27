# Sighmonk mods

<p align="center">
  <a href="./sighmonk-core/README.md"><img src="./assets/branding/sighmonk-core/icon-128.png" width="72" alt="sighmonk's Core"></a>
  <a href="./sighmonk-summons/README.md"><img src="./assets/branding/sighmonk-summons/icon-128.png" width="72" alt="sighmonk's Summons"></a>
  <a href="./sighmonk-spells-gear/README.md"><img src="./assets/branding/sighmonk-spells-gear/icon-128.png" width="72" alt="sighmonk's Spells &amp; Gear"></a>
  <a href="./sighmonk-bosses/README.md"><img src="./assets/branding/sighmonk-bosses/icon-128.png" width="72" alt="sighmonk's Bosses"></a>
  <a href="./sighmonk-tokens/README.md"><img src="./assets/branding/sighmonk-tokens/icon-128.png" width="72" alt="sighmonk's Tokens"></a>
  <a href="./sighmonk-advancements/README.md"><img src="./assets/branding/sighmonk-advancements/icon-128.png" width="72" alt="sighmonk's Advancements"></a>
</p>

NeoForge mods for the Sighmonk RPG modpack on Minecraft 1.21.1. One module per
mod, one README per mod.

## Mods

| Module | Mod id | Version | Purpose |
| ------ | ------ | ------- | ------- |
| [sighmonk-core](./sighmonk-core/README.md) | `sighmonk_core` | 0.2.6 | Shared gameplay glue and the `/sighmonk` admin commands. |
| [sighmonk-summons](./sighmonk-summons/README.md) | `sighmonk_summons` | 0.15.1 | `/summons` orders for Iron's Spells summons, a radial wheel on V, a roster on Alt+V, per-player settings and a summon cap. |
| [sighmonk-spells-gear](./sighmonk-spells-gear/README.md) | `sighmonk_spells_gear` | 1.2.2 | Nine summon and ranged-weapon spells, per-spell skill upgrades and skill-node unlocks, plus eight craftable signature class grimoires. |
| [sighmonk-bosses](./sighmonk-bosses/README.md) | `sighmonk_bosses` | 1.5.1 | Four apocalypse bosses, four Dragon Crystal blocks and the ritual that summons the Ender Dragon Reborn. |
| [sighmonk-tokens](./sighmonk-tokens/README.md) | `sighmonk_tokens` | 0.3.2 | `skill_token` and `dragon_token` items that spend Pufferfish Skills points into one tree. |
| [sighmonk-advancements](./sighmonk-advancements/README.md) | `sighmonk_advancements` | 0.1.7 | Clickable advancement announcements and a screen that focuses the last earned advancement. |
| [sighmonk-testkit](./sighmonk-testkit/README.md) | `sighmonk_testkit` | 0.1.0 | Dev-only client HTTP bridge for scripted agent checks. Attached to GitHub releases only, never published to Modrinth or CurseForge. |

Each published module README carries that mod's features, dependencies with
versions, keybinds, commands and config keys, and is the source the store
description is trimmed from. The testkit README documents the dev-only agent
bridge; its jar rides along on GitHub releases and is never uploaded to the
storefronts.

## Requirements

- Minecraft 1.21.1, NeoForge 21.1.268, Java 21.
- `sighmonk-core` treats Pufferfish's Skills and Curios as optional.
- `sighmonk-summons` needs Iron's Spellbooks; Curios is optional.
- `sighmonk-spells-gear` needs Iron's Spellbooks and Curios; Pufferfish's Skills,
  Iron's Artifice and Apothic Attributes are optional.
- `sighmonk-bosses` needs GeckoLib 4.9.6 or newer; its ritual needs Fiw Bosses
  with the `sighmonk_ender_dragon_reborn` definition.
- `sighmonk-tokens` needs Pufferfish's Skills 0.19.2 or newer.
- `sighmonk-advancements` has no hard dependencies; it must be installed on the server
  and the client of a pack that wants clickable advancements.
- `sighmonk-testkit` is a client-only dev tool with no mod dependencies; it is
  not part of the player pack and is not required to play.

## Install

Download the jars from the [latest release](https://github.com/sighmonk/sighmonk-mods/releases/latest)
and put them in the instance's `mods/` folder with each mod's own dependencies
from the table above. Every published module jar and the dev-only
`sighmonk_testkit` jar are attached to the release; only the six published mods
are uploaded to Modrinth and CurseForge.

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

That run loads `sighmonk_core`, `sighmonk_summons` and `sighmonk_spells_gear`
at once, because the summons project registers those source sets in its `mods`
block. The other modules keep their own runs for isolated testing, e.g.
`.\gradlew.bat :sighmonk-bosses:runClient` loads only the boss and Dragon
Crystal content.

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

Agent-driven checks use the dev-only `sighmonk-testkit` module, the Prism agent
instance and the headless server smoke; the endpoints, config file and commands
are in [sighmonk-testkit/README.md](./sighmonk-testkit/README.md) and
[AGENTS.md](./AGENTS.md#agent-tooling). The testkit jar is attached to every
GitHub release and uploaded as the `testkit-jar` CI artifact; it is never
published to Modrinth or CurseForge.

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
- the tag is `v<release_version>` and every published module jar plus the
  dev-only `sighmonk_testkit` jar are attached,
- every published module is then uploaded to Modrinth and CurseForge from the
  same tag; the testkit is not in that publish matrix,
- an existing tag is skipped, so ordinary pushes to `main` stay green.

To cut a release, bump `mod_version` in the changed module and `release_version`
in the root `gradle.properties`, then merge to `main`. Every pull request is built
by `.github/workflows/ci.yml`. Storefront tokens, project ids and the local
publish commands are in [docs/publishing.md](./docs/publishing.md).

## Layout

```
gradle.properties         shared Minecraft / NeoForge / Parchment versions,
                          release_version for the GitHub release
settings.gradle           module list
sighmonk-core/            shared glue mod
sighmonk-summons/         summon orders and the radial order wheel
sighmonk-spells-gear/     Iron's Spells spells, upgrades, unlocks and class grimoires
sighmonk-bosses/          apocalypse bosses, Dragon Crystals and the reborn ritual
sighmonk-tokens/          skill token item and its allocation menu
sighmonk-advancements/    clickable advancement announcements and screen focus
sighmonk-testkit/         dev-only client HTTP bridge for agent checks, GitHub release asset only
docs/item-tiers.md        the rarity tier list every item is audited against
docs/third-party.md       code derived from third-party mods, with licences
scripts/launch-pack.ps1   launches the modpack agent instance with a locally built jar
scripts/server-smoke.ps1  headless server smoke with `/sighmonk selfcheck` over RCON
```

## Contributing

Every change starts as a GitHub issue, happens on an `<issue>-<slug>` branch and
lands through a pull request into `main`; see [AGENTS.md](./AGENTS.md).

## License

All modules are all rights reserved. [LICENSE](./LICENSE) carries the full text,
applies to every module, and states the one permission the pack needs: the unmodified
jars may be included in and redistributed as part of the Sighmonk modpack, Foursworn,
with attribution. Every module repeats its `mod_license` in `gradle.properties` for the
mod list, but `LICENSE` is the governing text.

`sighmonk-advancements` is reserved except for the files it derives from
[Interactive Achievment Messages](https://github.com/alchemyyy/InteractiveAchievmentMessages).
Those stay MIT and keep their upstream notice, reproduced in
[sighmonk-advancements/LICENSE](./sighmonk-advancements/LICENSE). Code derived from
third-party mods is listed in [docs/third-party.md](./docs/third-party.md).
