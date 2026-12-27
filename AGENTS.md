# Sighmonk mods

NeoForge 1.21.1 multi-module Gradle repo for the small Java mods that tune the
Sighmonk RPG modpack. One module per mod; the modpack itself lives in
`C:\path\to\sighmonk-modpack` and stays data-first.

## Pins

- Minecraft 1.21.1, NeoForge 21.1.268, Java 21 bytecode
- Gradle runs on a Java 25 JVM: CurseForgeGradle 1.3.33 is compiled for 25. The
  `java.toolchain` in the root build stays on 21, so the mods still target 21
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
sighmonk-testkit/         dev-only client HTTP bridge, attached to GitHub releases only
scripts/
  launch-pack.ps1         builds a module and launches the agent Prism instance
  server-smoke.ps1        runServer smoke with RCON + /sighmonk selfcheck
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
.\gradlew.bat :sighmonk-core:modrinth
.\gradlew.bat :sighmonk-core:curseforge
.\gradlew.bat :sighmonk-core:runGameTestServer
.\gradlew.bat :sighmonk-testkit:build
.\gradlew.bat :sighmonk-testkit:runClient -PsighmonkTestkit=true
.\scripts\launch-pack.ps1 -Module sighmonk-core
.\scripts\server-smoke.ps1 -Module sighmonk-core
.\gradlew.bat build
```

Gradle itself needs a Java 25 JVM (CurseForgeGradle is compiled for 25); the
scripts find Prism's bundled JRE 25 or an Adoptium JDK 25 when `JAVA_HOME` is
older. The mods still compile to Java 21 by toolchain.

The built jar lands in `<module>/build/libs/<mod_id>-<version>.jar`. The publish
tasks need `MODRINTH_TOKEN` / `CURSEFORGE_TOKEN` in the environment; see
[docs/publishing.md](./docs/publishing.md).

## Adding a module

1. Copy the `sighmonk-core` folder to `sighmonk-<name>`.
2. Change `mod_id`, `mod_name`, `mod_group_id` and the package in
   `<module>/gradle.properties` and `src/main/java`.
3. Add `include 'sighmonk-<name>'` to `settings.gradle`.
4. Rename the `@Mod` class constant and keep `mod_id` in sync with
   `neoforge.mods.toml`.

Do not add a module for something a datapack or Pufferfish Skills tree can express.

Give every published module a `modrinth_slug` in its `gradle.properties` and add
it to the `publish` matrix in `.github/workflows/release.yml`;
`curseforge_project_id` follows once the CurseForge page exists. Dev-only modules
such as `sighmonk-testkit` skip the storefronts and only attach their jar in the
`release` job. Details in [docs/publishing.md](./docs/publishing.md).

## Rules

- The mod must not assume the other repos exist at build time. Every dependency is
  either a Maven coordinate or a jar in `<module>/libs/` (gitignored).
- Keep `mod_id` lowercase and stable; renaming it breaks world data and mod list
  filters.
- Client-only code goes behind `@Mod(dist = Dist.CLIENT)` or a client source set,
  never in the common class.
- Bump `mod_version` in `<module>/gradle.properties` for every build you hand to a
  player; the pack pins exact versions. A published version number cannot be
  reused, so the bump is also what makes a storefront upload possible.
- A dependency added to `neoforge.mods.toml` needs its Modrinth project id and
  CurseForge slug in `gradle/publish.gradle`, or the storefront relation is
  skipped.
- Item rarity comes from [docs/item-tiers.md](./docs/item-tiers.md) and lives as a
  constant next to the registration call. Never set a name colour with a `§` code,
  and add a new item to that page in the same pull request.

## Verification

- `.\gradlew.bat :<module>:build` must pass with no new warnings.
- `.\gradlew.bat :<module>:runClient` for anything touching gameplay code; a mod
  that loads but crashes on world join is not done.
- `.\gradlew.bat :<module>:runGameTestServer` for headless behavior checks; CI
  runs every module's suite in the `gametests` job on pull requests and `main`,
  so a failing GameTest blocks the PR. See [Agent tooling](#agent-tooling).

## Agent tooling

### Testkit (`sighmonk-testkit`)

`sighmonk-testkit` is a client-only, dev-only module that lets an agent drive a
running client from scripts. It is never published to Modrinth or CurseForge: it
has no `modrinth_slug`, does not apply `gradle/publish.gradle`, and is not in the
publish matrix. Its jar is attached to the GitHub release by
`.github/workflows/release.yml` and uploaded as the `testkit-jar` CI artifact.

- **Off by default.** Enable the listener either with `-Dsighmonk.testkit=true`
  on the game JVM or with `enabled = true` in
  `<gameDir>/config/sighmonk-testkit.toml`. Precedence is system property, then
  the file, then off: `-Dsighmonk.testkit=false` disables it even when the file
  says `true`. Without either the mod logs `HTTP control is disabled` and opens
  no listener. For a dev run:
  `.\gradlew.bat :sighmonk-testkit:runClient -PsighmonkTestkit=true`
  (`-Psighmonk.testkit=true`, `-Psighmonk.testkit.port=...` and
  `-Psighmonk.testkit.token=...` also work). In the pack agent instance create
  `config/sighmonk-testkit.toml` with `enabled = true` instead of editing the
  Prism `instance.cfg` JVM arguments.
- **Config file.** `<gameDir>/config/sighmonk-testkit.toml` holds
  `enabled = true` and optionally `port = 25560` and `token = "..."`. In dev runs
  `<gameDir>` is `sighmonk-testkit/run`. System properties override the file:
  `-Dsighmonk.testkit`, `-Dsighmonk.testkit.port` and
  `-Dsighmonk.testkit.token`.
- **Loopback and token.** The listener binds `127.0.0.1:25560` by default, never
  a LAN address. Every request needs `Authorization: Bearer <token>` or
  `X-Testkit-Token: <token>`. The token comes from `-Dsighmonk.testkit.token=...`,
  then the file's `token`, otherwise a random one per start; the resolved token
  is written to `<gameDir>/testkit.token` and never logged. A missing or wrong
  token answers `401`.
- **Endpoints:**

  | Method and path | Input | Answer |
  | --- | --- | --- |
  | `GET /health` | — | `{"ok":true,"mod":"sighmonk_testkit","thread":"..."}` |
  | `POST /command` | plain command text or `{"command":"..."}`; leading `/` optional | `{"ok":true,"command":"..."}`. Runs as the local player, `409` until a world is loaded. |
  | `GET /chat` | optional `?since=<index>` | `{"ok":true,"messages":[{"index":1,"text":"...","system":false}],"last":1}` for received chat since that index (last 200 kept). |
  | `POST /screen <id>` | `/screen/advancements`, `/screen/skills`, optional `?category=base` or `/screen/skills/base`; JSON `{"id":"skills","category":"base"}` also accepted | `{"ok":true,"screen":"skills","class":"..."}`. `advancements` opens the screen the game shows: Advancements Reloaded's screen when that mod is installed, the vanilla `AdvancementsScreen` otherwise. `skills` needs Pufferfish's Skills installed; `404` unknown id, `409` no world or mod missing. |
  | `GET /screens` | — | `{"ok":true,"available":["advancements","skills"],"current":"skills","currentClass":"...","inWorld":true,"ready":true,"world":"..."}` (`current`/`currentClass`/`world` are `null` when absent; `current` is `"advancements"` for Advancements Reloaded's screen too). Wait for `ready:true` before world changes. |
  | `GET /screenshot` | — | `image/png` bytes of the current main framebuffer. |
  | `POST /world new\|load <name>` | `/world/new/<name>`, `/world/load/<name>`, body `new <name>` or JSON `{"action":"new","name":"..."}` | `{"ok":true,"action":"new","name":"..."}`. `new` refuses an existing save (`409`), `load` needs one (`404`); names match `[A-Za-z0-9 _.-]{1,64}` and may not contain `..`. Reloading from inside a world disconnects to the title first. |
  | `POST /quit` | — | `{"ok":true}`, then the client stops cleanly. |

  All answers are JSON unless noted; errors are `{"ok":false,"error":"..."}` with
  `400`, `401`, `404`, `405`, `409`, `413`, `500` or `504` as appropriate.

CI uploads the built `sighmonk_testkit-*.jar` as the `testkit-jar` artifact on
every run. Download the latest `main` build with:

```powershell
$run = gh run list --workflow ci.yml --branch main --limit 1 --json databaseId --jq '.[0].databaseId'
gh run download $run -n testkit-jar
```

The testkit is attached to the GitHub release but never in the `publish` job or
publish matrix; the CI `build` job fails if `publish` references it or if the
release stops attaching `sighmonk-testkit/build/libs/*.jar`. Download a released
testkit jar with:

```powershell
gh release download --repo sighmonk/sighmonk-mods -p 'sighmonk_testkit-*.jar'
```

### GameTests

Each module's GameTest classes sit under
`@GameTestHolder(<mod_id>)` and the `runGameTestServer` task uses the module's
`run/gametest` directory and `empty` structure template. Run them with
`.\gradlew.bat :<module>:runGameTestServer`. `sighmonk-core`, `sighmonk-summons`,
`sighmonk-spells-gear`, `sighmonk-bosses`, `sighmonk-tokens` and
`sighmonk-advancements` have the game-test server run; the tests cover module
registries and data loading, `/sighmonk selfcheck`, the advancement cycle and
custom stats, token rules, boss assets/phases, spells/upgrades/unlocks and
summon rules.

CI runs all six suites in the `gametests` job on every pull request and push to
`main`, and `gametests` is a required check. Run one module locally with
`.\gradlew.bat :<module>:runGameTestServer`; CI passes `--no-parallel` because
the root `gradle.properties` enables parallel builds and six GameTest servers
would otherwise start together.

Pack-side KubeJS and third-party commands such as `/sighmonk playtest`,
`/sighmonk locate` and `/boss validate` are not present in an isolated module
GameTest server; verify them on the pack's headless server (see the pack's
`docs/agent-testing.md` and `scripts/agent-server.ps1`).

### Launching and server smoke

- `.\scripts\launch-pack.ps1 [-Module sighmonk-core]` builds the module, installs
  its jar into the agent Prism instance and launches that instance through the
  Prism 12 CLI (`-l "<instance id>"`). The instance comes from `-Instance`, then
  `FOURSWORN_AGENT_INSTANCE`, then the default `Foursworn Agent` under
  `%APPDATA%\PrismLauncher\instances`. Prism is found from a running launcher,
  `C:\PrismLauncher\prismlauncher.exe`, `%LOCALAPPDATA%\Programs\PrismLauncher` or
  `%ProgramFiles%\PrismLauncher`. `-NoLaunch` updates the jar only; `-SkipBuild`
  skips Gradle.
- `.\scripts\server-smoke.ps1 [-Module sighmonk-core]` starts the module's
  `runServer` with RCON on `127.0.0.1` (writes `eula.txt` and
  `run/server.properties`, using a fresh RCON password per run), waits for
  `Done (` in `run/logs/latest.log`, sends `sighmonk selfcheck` over RCON and
  asserts the report's version matches `sighmonk-core/gradle.properties`,
  `skills=`, `bosses=`, `quests=` and `result=ok` are present. `-SkipBuild`,
  `-NoStop`, `-Assert <regex>`, `-RconPort`, `-ServerPort` and `-TimeoutSeconds`
  tune it. `-PackServer` instead copies the built jar into the pack's
  `.agent\server\mods` (provisioned by the pack's `scripts/agent-server.ps1`) and
  uses that script to start, run `sighmonk selfcheck` and stop the server,
  requiring loaded skill ids and non-empty valid boss/quest data.
- `/sighmonk selfcheck` itself is documented in
  [sighmonk-core/README.md](./sighmonk-core/README.md); it prints one line with
  `version=`, `skills=`/`skill_ids=`, `bosses=`/`fiw_bosses=`,
  `quests=`/`heracles=` and `result=ok|invalid`.

## Related

- [sighmonk/foursworn](https://github.com/sighmonk/foursworn) - the packwiz
  modpack these mods are built for; the local checkout is
  `C:\path\to\sighmonk-modpack`, and "the modpack" always means that repository.
- Module map: `sighmonk-core` (sighmonk's Core), `sighmonk-advancements`
  (sighmonk's Advancements), `sighmonk-bosses` (sighmonk's Bosses),
  `sighmonk-spells-gear` (sighmonk's Spells & Gear), `sighmonk-summons`
  (sighmonk's Summons) and `sighmonk-tokens` (sighmonk's Tokens);
  `sighmonk-testkit` is the dev-only agent bridge; its jar is attached to GitHub
  releases but never published to storefronts.
- Gameplay data, quests, skill trees and KubeJS live in the pack; Java behaviour
  lives here.
- [docs/third-party.md](./docs/third-party.md) - modules that carry code from another
  project, with the licence and notice for each.
