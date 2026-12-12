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

## Icons and textures

- Author every icon as a clean, flat SVG in `tools/icons/`; no gradients or
  filters. Spell icons use a `32x32` viewBox, mob-effect icons `18x18`.
- Rasterise with `cd tools/icons; npm run render`. `pixelate.mjs` renders the
  SVG at 8x, area-averages each pixel block, snaps the result to a 16-colour
  median-cut palette and hard-alpha thresholds it, so the output is real
  pixel art rather than a blurry downscale.
- Output paths: spell icons to
  `sighmonk-spells-gear/src/main/resources/assets/sighmonk_spells_gear/textures/gui/spell_icons/<spell_id>.png`,
  effect icons to `.../textures/mob_effect/<effect_id>.png`.
- Mod logos live on a `32x32` grid in `tools/icons/logos/<slug>.svg`; run
  `cd tools/icons; npm run branding` to write `assets/branding/<slug>/`
  (icons 16-512 px, banners 1920x1080 and 1400x400) and copy the 128 px icon to
  `<module>/src/main/resources/<mod_id>_logo.png` for `logoFile`.
- Keep the palette small and the silhouette readable at 16 px; do not ship
  smooth vector renders or anti-aliased edges.
