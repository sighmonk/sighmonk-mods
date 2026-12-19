# sighmonk's Spells & Gear

Nine Iron's Spellbooks spells for the summoner and ranged-weapon classes, the
Pufferfish Skills rewards that upgrade and unlock Iron's spells per player, and
one signature grimoire for every subclass.

## Spells

| Spell | School | Rarity | Max level | Cooldown | Cast | What it does |
| ----- | ------ | ------ | --------- | -------- | ---- | ------------ |
| Castle | Holy | Rare | 3 | 20 s | 10 ticks | Swap places with a summon, shield both and pull nearby enemies onto the summon. |
| All for One | Nature | Epic | 4 | 60 s | 10 ticks | Consume your other summons into one vessel for 30 s. |
| Taunt | Evocation | Uncommon | 3 | 30 s | 10 ticks | Grow and heal your summons, force nearby enemies onto them and reflect half the damage they take, for 15 s. |
| Marksman's Focus | Nature | Uncommon | 3 | 40 s | 20 ticks | More arrow damage and velocity and a faster bow draw for 20 s at level 1. |
| Steady Aim | Evocation | Uncommon | 3 | 40 s | 20 ticks | Tighter spread, faster fire and reloads and no in-air accuracy penalty for 20 s. |
| Piercing Volley | Nature | Rare | 3 | 45 s | instant | More arrow and projectile damage for 10 s. |
| Quick Hands | Evocation | Rare | 3 | 45 s | instant | Every firearm reload finishes on the next tick for 6 s at level 1. Ammo is still consumed. |
| Unending Powder | Fire | Rare | 3 | 60 s | instant | Shots stop consuming ammunition and cycle 15% faster for 8 s at level 1. |
| True Shot | Nature | Uncommon | 3 | 45 s | instant | Draw speed doubles and arrows fly 20% faster for 6 s. |

Mana costs are the usual Iron's Spells base plus per-level step: Castle 40 + 10,
All for One 80 + 20, Taunt 30 + 10, Marksman's Focus 35 + 10, Steady Aim 35 + 10,
Piercing Volley 30 + 10, Quick Hands 40 + 10, Unending Powder 45 + 15, True Shot
30 + 10. All nine are craftable scrolls.

### Summon spells

**Castle** needs at least one of your own summons. The target is the summon under
the crosshair within 24 blocks, otherwise the nearest one. The two swap places
through a safe-spot search, both get Absorption II for 10 s, and every enemy within
10 blocks that can attack the summon is retargeted onto it. Your other summons
within 10 blocks get the absorption too.

**All for One** needs two or more own summons. The vessel is the crosshair target
or the nearest summon; every other Iron's summon is consumed, nearest first, up to
`all_for_one.absorbed_per_level` per spell level and never more than
`all_for_one.max_absorbed`. The vessel gains half of each absorbed summon's max
health and attack damage as an attribute bonus, one `+0.1` scale step per absorbed
summon, is healed to full and carries the buff for 30 s. When the buff ends the
modifiers are removed again.

**Taunt** needs at least one summon. Each summon gets `+40%` of its own max
health, `+0.15` scale and is healed by the bonus amount for 15 s. Enemies within 12
blocks of the caster switch to the nearest summon, the tracker keeps pulling
enemies within 8 blocks of each summon back onto it, and any non-friendly attacker
that damages a taunted summon takes half the damage back as thorns (at least 1).

### Ranged buffs

All six are self buffs built from attribute modifiers and are scaled by spell
power; the in-air penalty of Steady Aim is the one fixed value. Effect values per
spell level:

| Spell | Level 1 | Level 2 | Level 3 | Duration |
| ----- | ------- | ------- | ------- | -------- |
| Marksman's Focus | +15% arrow damage, +10% arrow velocity, +20% draw speed | +20%, +12.5%, +25% | +25%, +15%, +30% | 20 / 25 / 30 s |
| Steady Aim | -0.15 spread, +25% fire rate, +20% reload speed, -0.5 in-air penalty | -0.20, +30%, +25% | -0.25, +35%, +30% | 20 s |
| Piercing Volley | +10% arrow damage, +15% projectile damage | +15%, +20% | +20%, +25% | 10 s |
| Quick Hands | reload finishes next tick | same | same | 6 / 7 / 8 s |
| Unending Powder | no ammo use, +15% fire rate | same | same | 8 / 9 / 10 s |
| True Shot | +100% draw speed, +20% arrow velocity | same | same | 6 s |

Marksman's Focus, Steady Aim and Piercing Volley read Apothic Attributes and Iron's
Artifice attributes; without those mods the attributes are absent and the spell
simply has nothing to modify.

## Grimoires

Eight EPIC spellbooks, one per class and subclass, that pair Iron's Spells slots
with a small attribute bonus.

| Item | Tree | Attributes |
| ---- | ---- | ---------- |
| `fighter_grimoire` | Fighter | +15% summon damage, +10% spell resistance |
| `artillery_grimoire` | Artillery | +10% spell power, +200 max mana |
| `juggernaut_grimoire` | Juggernaut | +15% spell resistance, +4 max health |
| `skirmisher_grimoire` | Skirmisher | +10% cast time reduction, +5% movement speed |
| `gunner_grimoire` | Gunner | +10% fire rate, +15% reload speed |
| `marksman_grimoire` | Marksman | +10% draw speed, +10% arrow damage |
| `spellslinger_grimoire` | Spellslinger | +10% cooldown reduction, +10% mana regen |
| `archmage_grimoire` | Archmage | +15% spell power, +250 max mana |

Every grimoire has 12 spell slots, sits in the `curios:spellbook` tag, renders on
the player, lives in the `sighmonk_spells_gear:items` creative tab (right after
Combat) and carries a one-line flavour text.

Each grimoire is crafted from 4 `irons_spellbooks:dragonskin`, 2
`irons_spellbooks:arcane_essence`, 1 `irons_spellbooks:blood_rune`, 1 school rune
and a `irons_spellbooks:ruined_book`. The school rune names the subclass; the
fighter's is blood, so its recipe carries two blood runes.

| Grimoire | School rune |
| -------- | ----------- |
| `fighter_grimoire` | `irons_spellbooks:blood_rune` |
| `artillery_grimoire` | `irons_spellbooks:fire_rune` |
| `juggernaut_grimoire` | `irons_spellbooks:ice_rune` |
| `skirmisher_grimoire` | `irons_spellbooks:holy_rune` |
| `gunner_grimoire` | `irons_spellbooks:lightning_rune` |
| `marksman_grimoire` | `irons_spellbooks:nature_rune` |
| `spellslinger_grimoire` | `irons_spellbooks:ender_rune` |
| `archmage_grimoire` | `irons_spellbooks:evocation_rune` |

Dragonskin only drops from the Ender Dragon, so the books are a post-first-dragon
craft.

## Config

`config/sighmonk_spells_gear-common.toml`:

| Key | Default | Range | Meaning |
| --- | ------- | ----- | ------- |
| `all_for_one.absorbed_per_level` | `3` | 1-64 | Summons All for One may absorb per spell level. |
| `all_for_one.max_absorbed` | `10` | 1-64 | Hard cap on absorbed summons per cast. |
| `gated_spells` | `[]` | | Spells every player must learn before casting or crafting. |

All for One absorbs `min(max_absorbed, absorbed_per_level * level)` summons.

## Commands

`/sighmonk-spells-gear unlocks ...` requires permission level 2 and exists for debugging
and migrations:

| Command | Effect |
| ------- | ------ |
| `/sighmonk-spells-gear unlocks list [player]` | Lists every gated spell and whether the player has it. |
| `/sighmonk-spells-gear unlocks grant <player> <spell>` | Unlocks a gated spell for the player. |
| `/sighmonk-spells-gear unlocks revoke <player> <spell>` | Forgets a gated spell for the player. |

`/learnSpell learn <id>` from Iron's Spells still works for admins.

## Spell upgrade rewards

`sighmonk-spells-gear` registers the Pufferfish Skills reward `sighmonk:spell_upgrade`. One node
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

`sighmonk-spells-gear` can require a spell to be learned per player, exactly like the eldritch school.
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

Both rewards are only registered when Pufferfish's Skills is loaded.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Iron's Spells 'n Spellbooks | `1.21.1-3.16` or newer | Required. |
| Curios | 9.6.1 or newer | Required; the grimoires render and work from the spellbook slot. |
| Pufferfish's Skills | 0.19.2 or newer | Optional; enables the spell upgrade and spell unlock rewards. |
| Iron's Arms 'n Artifice | `1.21.1-1.2.0` or newer | Optional; the firearm attributes used by Steady Aim, Quick Hands and Unending Powder. |
| Apothic Attributes | 2.11.0 or newer | Optional; the bow attributes used by Marksman's Focus, Piercing Volley and True Shot. |

## Known limits

- Spell targeting never picks another player's summons, only the caster's own.
- All for One consumes Iron's summons only; tamed pets are left alone.
- The ranged buffs modify attributes, so a spell whose attribute mod is missing
  (Apothic Attributes or Iron's Artifice absent) still casts but changes little.
- Spell upgrades cover `cooldown`, `cast_time`, `mana` and `power` only.

## Install

Drop `sighmonk_spells_gear-<version>.jar` into the instance's `mods/` folder, next to
Iron's Spells and Curios. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest)
for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-spells-gear:build
```

## Content Disclosures

- **AI-generated or assisted code:** Parts of the code were written with the
  help of generative AI.
- **Icons and images:** The icons are SVGs made by hand and pixelated
  algorithmically. No generative AI was used to generate these icons or any
  other images.

## Licence

All rights reserved; [LICENSE](../LICENSE)
has the full text and the permission to ship the jar in the Sighmonk modpack.
