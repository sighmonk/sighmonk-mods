# Sighmonk mods

NeoForge 1.21.1 multi-module Gradle repo for the small Java mods that tune the
Sighmonk RPG modpack. One module per mod; the modpack itself lives in
`C:\path\to\sighmonk-modpack` and stays data-first.

## Pins

- Minecraft 1.21.1, NeoForge 21.1.268, Java 21
- ModDevGradle 2.0.149, Gradle wrapper 9.2.1
- Shared versions in `gradle.properties`, per-mod metadata in `<module>/gradle.properties`

## Layout

```
build.gradle              root: plugin declaration, shared java toolchain
settings.gradle           module list
gradle.properties         MC / NeoForge / Parchment versions
sighmonk-core/
  gradle.properties       mod_id, mod_name, mod_version, ...
  build.gradle            neoForge block, runs, mod metadata expansion
  src/main/java/          sources
  src/main/resources/     assets, data
  src/main/templates/     neoforge.mods.toml template
```

## Workflow

- Every change starts as a GitHub issue. Work on a branch named
  `<issue-number>-<short-slug>` and land it through a pull request into `main`;
  never commit to `main` directly.
- Commits are authored by the repo owner (`git config user.name` / `user.email`).
  No co-author trailers, no "generated with" footers, no AI attribution.
- Reference the issue in the PR body (`Closes #<n>`) so it closes on merge.

## Commands

```powershell
.\gradlew.bat :sighmonk-core:build
.\gradlew.bat :sighmonk-core:runClient
.\gradlew.bat :sighmonk-core:runData
.\gradlew.bat build
```

The built jar lands in `<module>/build/libs/<mod_id>-<version>.jar`.

## Adding a module

1. Copy the `sighmonk-core` folder to `sighmonk-<name>`.
2. Change `mod_id`, `mod_name`, `mod_group_id` and the package in
   `<module>/gradle.properties` and `src/main/java`.
3. Add `include 'sighmonk-<name>'` to `settings.gradle`.
4. Rename the `@Mod` class constant and keep `mod_id` in sync with
   `neoforge.mods.toml`.

Do not add a module for something a datapack or Pufferfish Skills tree can express.

## Rules

- The mod must not assume the other repos exist at build time. Every dependency is
  either a Maven coordinate or a jar in `<module>/libs/` (gitignored).
- Keep `mod_id` lowercase and stable; renaming it breaks world data and mod list
  filters.
- Client-only code goes behind `@Mod(dist = Dist.CLIENT)` or a client source set,
  never in the common class.
- Bump `mod_version` in `<module>/gradle.properties` for every build you hand to a
  player; the pack pins exact versions.
- Item rarity comes from [docs/item-tiers.md](./docs/item-tiers.md) and lives as a
  constant next to the registration call. Never set a name colour with a `§` code,
  and add a new item to that page in the same pull request.

## Verification

- `.\gradlew.bat :<module>:build` must pass with no new warnings.
- `.\gradlew.bat :<module>:runClient` for anything touching gameplay code; a mod
  that loads but crashes on world join is not done.

## Related

- [sighmonk/foursworn](https://github.com/sighmonk/foursworn) - the packwiz
  modpack these mods are built for; the local checkout is
  `C:\path\to\sighmonk-modpack`, and "the modpack" always means that repository.
- Module map: `sighmonk-core` (sighmonk's Core), `sighmonk-advancements`
  (sighmonk's Advancements), `sighmonk-bosses` (sighmonk's Bosses),
  `sighmonk-spells-gear` (sighmonk's Spells & Gear), `sighmonk-summons`
  (sighmonk's Summons) and `sighmonk-tokens` (sighmonk's Tokens).
- Gameplay data, quests, skill trees and KubeJS live in the pack; Java behaviour
  lives here.
- [docs/third-party.md](./docs/third-party.md) - modules that carry code from another
  project, with the licence and notice for each.
