# Sighmonk Gear

Signature class grimoires for the Sighmonk RPG modpack: eight Epic spellbooks, one
per class and subclass, that pair Iron's Spells slots with a small attribute bonus.

## Grimoires

| Item | Tree | Attributes |
| ---- | ----- | ---------- |
| `fighter_grimoire` | Fighter | +15% summon damage, +10% spell resistance |
| `artillery_grimoire` | Artillery | +10% spell power, +200 max mana |
| `juggernaut_grimoire` | Juggernaut | +15% spell resistance, +4 max health |
| `skirmisher_grimoire` | Skirmisher | +10% cast time reduction, +5% movement speed |
| `gunner_grimoire` | Gunner | +10% fire rate, +15% reload speed |
| `marksman_grimoire` | Marksman | +10% draw speed, +10% arrow damage |
| `spellslinger_grimoire` | Spellslinger | +10% cooldown reduction, +10% mana regen |
| `archmage_grimoire` | Archmage | +15% spell power, +250 max mana |

Percentages are `ADD_MULTIPLIED_BASE`; the max health and max mana values are flat
additions. The gunner bonuses need Iron's Arms 'n Artifice and the marksman bonuses
need Apothic Attributes; without those mods the corresponding attribute is skipped
and the book keeps its other bonus.

Every grimoire is:

- EPIC rarity, fire resistant and stacks to one,
- an Iron's Spells spellbook with 12 spell slots,
- in the `curios:spellbook` tag, so it renders on the player and works from the
  Curios slot,
- listed in the Combat creative tab,
- carrying a one-line flavour text tooltip.

The books have no recipes. They are quest and loot rewards handed out by the pack.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Iron's Spells 'n Spellbooks | `1.21.1-3.16` or newer | Required. |
| Curios | 9.6.1 or newer | Required. |
| Iron's Arms 'n Artifice | `1.21.1-1.2.0` or newer | Optional; gunner attributes. |
| Apothic Attributes | 2.11.0 or newer | Optional; marksman attributes. |

There is no config file, command or keybind.

## Known limits

- The grimoires are defined by data only through the pack; the mod ships no
  recipes and no loot tables for them.
- A grimoire is a spellbook first: its attribute bonus applies the same way as
  any Iron's Spells spellbook bonus, while the book is equipped or held.

## Install

Drop `sighmonk_gear-<version>.jar` into the instance's `mods/` folder, next to
Iron's Spells and Curios. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Models and textures

The item models and their textures are generated, never hand-edited:

```powershell
python tools/books/generate_books.py          # rewrite all eight books
python tools/books/generate_books.py --check  # validate what is in the repo
```

Each grimoire is a plain 3D model drawn from a 32x32 atlas, one texel per model
unit on the leather. The protruding detail is deliberately chunky: the clasp,
gem, badge, corner pieces, ribbon and spine bands are at least half a unit thick
and sample 2x2 blocky plates, so nothing renders as a hairline at item scale.
Emblems are 5x5 blocky bitmaps on the cover.

The GUI icon is a separate 16x16 `minecraft:item/generated` sprite. `--check`
fails if a UV leaves the painted atlas or lands on a transparent texel, if a
model element is thinner than 0.5 units, or if two subclasses' icons differ in
fewer than eight texels. Model UVs stay in the 16-unit space because 1.21.1
ignores `texture_size`.

## Build

```powershell
.\gradlew.bat :sighmonk-gear:build
```

## Licence

All rights reserved.
