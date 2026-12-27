# Publishing

Every release goes to three places: the GitHub release with the six published
jars plus the dev-only testkit jar, Modrinth and CurseForge. The storefront
uploads run from the same tag, so a release is one merge to `main` — nothing is
uploaded by hand after the projects exist.

- `.github/workflows/release.yml` keeps the GitHub release exactly as before and
  attaches `sighmonk-testkit/build/libs/*.jar` alongside the published module
  jars.
- Its `publish` job then runs once per published module against Modrinth and
  CurseForge; the testkit is not in that matrix.
- `gradle/publish.gradle`, applied at the end of every published module build,
  holds the configuration. `gradle/publish.gradle` is the only place publishing
  behaviour lives. Dev-only modules such as `sighmonk-testkit` do not apply it,
  carry no `modrinth_slug`, and are not in the publish matrix; their jars can
  still be attached to the GitHub release.

## One-time setup

These steps need the owner's accounts and are done once per storefront.

### Modrinth

1. Create a personal access token at <https://modrinth.com/settings/account>
   with the `VERSION_CREATE`, `PROJECT_WRITE` and `PROJECT_READ` scopes.
2. Create one project per module. The slug must match `modrinth_slug` in the
   module's `gradle.properties`: `sighmonk-core`, `sighmonk-summons`,
   `sighmonk-spells-gear`, `sighmonk-bosses`, `sighmonk-tokens`,
   `sighmonk-advancements`.
3. Pick the licence. The mods are all rights reserved, so choose the custom
   licence option and point it at
   <https://github.com/sighmonk/sighmonk-mods/blob/main/LICENSE>, which carries
   `LicenseRef-Proprietary`.
4. Add the token as the `MODRINTH_TOKEN` repository secret.

### CurseForge

1. Create one project per module in the CurseForge panel. There is no API that
   creates a project, and the first file needs their review.
2. Copy each project's numeric id from its overview page into
   `curseforge_project_id` in the module's `gradle.properties`.
3. Generate an API key and add it as the `CURSEFORGE_TOKEN` repository secret.

Both storefronts review new projects and files. A green `publish` job means the
upload was accepted; the page can stay in moderation afterwards.

## Running a publish locally

The tasks read tokens from the environment and never from a file.

```powershell
$env:MODRINTH_TOKEN = 'mrp_...'
$env:CURSEFORGE_TOKEN = '...'
.\gradlew.bat :sighmonk-spells-gear:modrinth
.\gradlew.bat :sighmonk-spells-gear:curseforge
```

`modrinth` and `curseforge` both depend on the jar, the credential check and the
existing-version check, so they are safe to rerun: a version number that is
already on the storefront is skipped with a message instead of uploaded twice.

`modrinthSyncBody` rewrites the project body from the module `README.md` and runs
as part of `modrinth`. Only the `modrinth` task needs `VERSION_CREATE`;
`modrinthSyncBody` alone needs `PROJECT_WRITE`.

## Where the metadata comes from

| Source | Used for |
| ------ | -------- |
| `<module>/gradle.properties` | `mod_version`, `mod_name`, `modrinth_slug`, `curseforge_project_id` |
| `<module>/src/main/templates/META-INF/neoforge.mods.toml` | required, optional and incompatible dependencies |
| `<module>/README.md` | the project body, minus its `## Build` section |
| `gradle/publish.gradle` | Modrinth project ids and CurseForge slugs of the mods the metadata references |
| git | the changelog: commits that touched the module since the previous `v*` tag |

The upload always sends `1.21.1`, `NeoForge` and the `Client`/`Server`
environment tags that CurseForge has required since 2026-07-15. A mod that needs
one side only sets `publish_environment=client` or `publish_environment=server`
in its `gradle.properties`; the default is `both`. Modrinth gets the same value
as the version environment (`client_only`, `server_only`, `client_and_server`),
which is where Modrinth stores it; the project page shows it once a version
carries one.

## Adding a module

After the module builds, for a module that goes to the storefronts:

1. Add `modrinth_slug` and, once the page exists, `curseforge_project_id` to
   `<module>/gradle.properties`.
2. Add the module to the `publish` matrix in `.github/workflows/release.yml`.
   Dev-only modules such as `sighmonk-testkit` skip both steps and the publish
   matrix; only their jar is attached to the GitHub release.
3. Create the two project pages, fill in the icon from
   `assets/branding/<module>/icon-512.png` and the banner from
   `assets/branding/<module>/banner-1400x400.png`.
4. If the module depends on a mod that is not in the `dependencyIds` map in
   `gradle/publish.gradle`, add its Modrinth project id and CurseForge slug
   there. Without an entry the relation is logged and skipped, so the storefront
   would not know the dependency.

## Limits

- The first version of a module cannot be published before its project page
  exists; Modrinth and CurseForge both reject an upload to an unknown project.
- A published version number is fixed. Re-publishing changed code means bumping
  `mod_version` first; the tasks skip a number that is already on the platform.
- The changelog is per module, while the GitHub release notes cover the whole
  release; both link to the same tag.
- Minotaur and CurseForgeGradle still use Gradle APIs that Gradle 10 removes, so
  the publish tasks print a deprecation notice. It is harmless on Gradle 9 and
  needs revisiting before a Gradle 10 upgrade.
- CurseForgeGradle 1.3.33 is compiled for Java 25, and Gradle configures it on
  every build, so every Gradle invocation needs a JVM 25 or newer. The compiled
  mods still target Java 21 through the toolchain.
