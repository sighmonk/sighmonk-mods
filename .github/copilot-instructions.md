# Copilot instructions

Read [AGENTS.md](../AGENTS.md) first; it defines the module layout, commands and
rules for this NeoForge repo.

Non-negotiables:

- Every change starts from a GitHub issue, on its own `<issue>-<slug>` branch, and
  lands via a pull request into `main`; never commit to `main` directly
  (see AGENTS.md → Workflow).
- One module per mod. Register new modules in `settings.gradle` and give each its
  own `gradle.properties` and unique `mod_id`.
- Keep `mod_id` in sync between `<module>/gradle.properties`, the `@Mod` annotation
  and the generated `neoforge.mods.toml`.
- Shared Minecraft / NeoForge / Parchment versions live in the root
  `gradle.properties`; do not hard-code them in a module.
- Client-only classes must not be referenced from common code.
- Bump `mod_version` when behaviour changes, and verify with
  `.\gradlew.bat :<module>:build`.
- Prefer solving a gameplay tweak in `C:\path\to\sighmonk-modpack` (config or
  Pufferfish Skills data) over writing Java here.
