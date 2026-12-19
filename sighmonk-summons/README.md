# Sighmonk Summons

Player orders for Iron's Spells summons: a radial order wheel on `V`, a roster on
`Alt+V`, the `/summons` commands, per-player settings and a summon cap driven by
an attribute.

## Control bracelet

`sighmonk_summons:control_bracelet` is crafted from four gold ingots around an
amethyst shard:

```text
 G
GAG
 G
```

It is RARE, stacks to one and can sit in a Curios charm or bracelet slot, the
offhand or anywhere in the inventory. While `require_control_item` is off (the
default) it is cosmetic; when it is on, every order and the wheel itself require
the bracelet.

## Orders

| Order | Behaviour |
| ----- | --------- |
| Follow | Stays near the owner and attacks whatever the owner last attacked, within `follow_focus_radius` and for `follow_focus_timeout_seconds`. |
| Stop | Holds its position. It does not patrol or chase; it only retaliates inside `stay_leash_radius` and walks back inside `stay_arrive_radius`. |
| Guard | Takes a slot around the owner. By default it only fights back when the owner or another summon was attacked, and it intercepts projectiles aimed at the owner. |
| Attack | Hunts the nearest valid target inside `aggressive_radius`; the leash to the owner is twice that radius. |
| Recall | Teleports every owned summon into a ring around the owner, clears their targets and re-anchors Stop orders. |
| Smart | Restores the per-summon modes saved from the roster instead of one order for all. |

## Keybinds and wheel

| Keybind | Default | Action |
| ------- | ------- | ------ |
| Open summon orders | `V` (hold) | Opens the wheel; release over a slice to apply it. |
| Open summon roster | `Alt+V` | Opens the roster screen. |

The wheel has six slices: Follow, Stop, Guard, Attack, Smart and Roster. The mouse
picks the slice, the inner disc is a dead zone, and highlighting follows the slice
under the cursor. Gated and locked slices are drawn grey with a barrier icon and
are skipped on release. Releasing over Roster opens the roster instead of sending
a command. Opening the wheel needs the control bracelet when the gate is on.

## Roster

`Alt+V` opens the roster and keeps the game running.

- The list shows every owned summon with its name, source (Iron's summon, tamed
  pet, familiar or Born in Chaos) and its current mode.
- Left-click selects a summon and shows its detail pane: health bar, attack damage,
  armour, movement speed, a short entity description and one button per order.
- Right-click a row to cycle its mode; the roster remembers the mode per summon.
- **Auto assign** picks modes from the stats: the upper half by damage output
  Attacks, then the tougher half of the rest Guards and the remainder Follows.
  Stop is never chosen automatically.
- **Restore** re-applies the modes remembered for each summon, the same set smart
  mode restores.
- **Settings** opens the per-player options below.
- The header counts the summons per mode (`F`, `A`, `S`, `G`) and shows
  `Summons: active/max`, i.e. Iron's summons against the cap attribute.
- Sitting tamed pets are left out of the roster and keep sitting.

## Commands

`/summons` only works for a player. `follow`, `stay`, `guard`, `aggressive` and
`recall` need their order enabled in the config and unlocked for the player.

| Command | Effect |
| ------- | ------ |
| `/summons follow` | All summons follow the player. |
| `/summons stay`, `/summons stop` | All summons hold their position. |
| `/summons guard [radius]` | All summons guard the player, default `behaviour.guard_radius`. The radius argument accepts `1` to `16`. |
| `/summons aggressive` | All summons attack everything nearby. |
| `/summons recall` | Teleports the summons to the player, then starts `recall_cooldown_seconds`. |
| `/summons status` | Lists up to twelve summons with their order and anchor. |
| `/summons smart [on\|off]` | Toggles or sets smart mode. |
| `/summons auto` | Runs the roster's auto assign. |
| `/summons unlock <order>` | Unlocks a gated order for the player. |
| `/summons lock <order>` | Permission level 2; removes an unlocked order again. |

Applying Follow, Stop, Guard or Attack from the wheel or a command turns smart
mode off, so the next Smart restores the roster modes again.

## Config

Both files are generated on the first run.

### `config/sighmonk_summons-common.toml`

`orders` - `follow`, `stay`, `guard`, `aggressive` and `recall`, all `true` by
default. A disabled order is rejected by `/summons` and by the wheel.

`behaviour`

| Key | Default | Range | Meaning |
| --- | ------- | ----- | ------- |
| `stay_leash_radius` | `16.0` | 1-64 | How far a Stop summon may chase. |
| `stay_arrive_radius` | `2.0` | 0.5-8 | How close it walks back. |
| `guard_radius` | `2.5` | 1-16 | Guard slot distance from the owner. |
| `guard_engage_radius` | `8.0` | 2-32 | How far a Guard summon looks for threats. |
| `guard_projectile_screening` | `true` | | Intercept projectiles flying at the owner. |
| `guard_projectile_radius` | `10.0` | 4-24 | Screening radius. |
| `guard_only_retaliate` | `true` | | Only fight back after the owner or a summon was attacked. |
| `guard_threat_memory_seconds` | `10` | 1-120 | How long a Guard summon remembers a threat. |
| `follow_focus_enabled` | `true` | | Follow summons attack the owner's last target. |
| `follow_focus_radius` | `24.0` | 4-64 | Range for that focus. |
| `follow_focus_timeout_seconds` | `8` | 1-120 | How long the focus lasts. |
| `aggressive_radius` | `24.0` | 4-48 | Target search radius; the owner leash is twice this. |
| `aggressive_targets_players` | `false` | | Default PvP toggle for new players. |
| `attack_passive_mobs` | `false` | | Default for attacking passive mobs. |
| `aggressive_excluded_entities` | `[]` | | Entity ids Attack never targets; a trailing `:*` matches a namespace. |
| `recall_cooldown_seconds` | `30` | 0-3600 | Cooldown between recalls. |

`compat`

| Key | Default | Meaning |
| --- | ------- | ------- |
| `controllable_pets` | `minecraft:wolf`, `minecraft:cat`, `minecraft:parrot`, two Born in Chaos minions, `alshanex_familiars:*` | Owned mobs that accept orders. Vanilla pet ids also match modded subclasses. |
| `control_all_owned_pets` | `false` | Also control every owned `OwnableEntity`, horses included. |
| `include_pets_in_roster` | `true` | Default for listing pets in the roster, auto assign and restore. |
| `pet_scan_radius` | `48.0` | 8-128; how far owned pets are looked for. |
| `friendly_fire` | `false` | Default for summons damaging their owner or each other. |

`progression`

| Key | Default | Meaning |
| --- | ------- | ------- |
| `smart_mode_enabled` | `true` | Allow the smart stance. |
| `gated_orders` | `[]` | Orders that must be unlocked per player. |
| `default_unlocked_orders` | `["follow"]` | Gated orders everyone has anyway. |
| `require_control_item` | `false` | Require the bracelet to command summons. |
| `enforce_max_summons` | `true` | Refuse new Iron's summons beyond the cap attribute. |

`client` - `show_hud_indicator` (`true`), `hud_offset_x` (`0`, -200 to 200) and
`hud_offset_y` (`0`, -100 to 100) place the order icon next to the hotbar.

`glow` - `glow_enabled` (`true`) and `glow_pets` (`true`), plus
`glow_color_follow` (`green`), `glow_color_stay` (`yellow`),
`glow_color_guard` (`blue`) and `glow_color_aggressive` (`red`). Colours are
vanilla chat colour names; Follow never glows because it is the default state.

### `config/sighmonk_summons-client.toml`

Client-only sound scaling, also reachable from the settings screen:

| Key | Default | Meaning |
| --- | ------- | ------- |
| `sound.summon_volume` | `0.0` | 0 is muted, 1 is full volume. |
| `sound.volume_idle` | `true` | Scale idle and ambient sounds. |
| `sound.volume_steps` | `false` | Scale footsteps. |
| `sound.volume_attack` | `false` | Scale attack and charge sounds. |
| `sound.volume_hurt` | `false` | Scale hurt and death sounds. |
| `sound.volume_other` | `false` | Scale everything else, growls and howls included. |

Only the checked groups are scaled; unchecked groups stay at full volume.

## Per-player settings

The settings screen stores six toggles per player, each defaulting to the common
config:

- glow Iron's summons,
- glow tamed pets and compat summons,
- include pets in the roster,
- friendly fire,
- attack passive mobs,
- PvP (attack other players).

## Summon cap

A player may keep at most `sighmonk_summons:max_summons` Iron's summons active.
The attribute is a synced `RangedAttribute`:

| Property | Value |
| -------- | ----- |
| Id       | `sighmonk_summons:max_summons` |
| Default  | `3` |
| Range    | `0..32` |

Only Iron's summons count. Tamed pets, Alshanex familiars and Born in Chaos
minions are never counted or refused, even when `compat.control_all_owned_pets`
is enabled. Summons already above the cap are left alone; the cap only blocks a
new summon from joining the world.

Set `progression.enforce_max_summons = false` in `config/sighmonk_summons-common.toml`
to turn enforcement off without changing the attribute.

### Pufferfish Skills

Because the modpack grants `puffish_skills:attribute`, the cap can be raised
from a skill tree node with no extra mod code:

```json
{
  "type": "puffish_skills:attribute",
  "data": {
    "attribute": "sighmonk_summons:max_summons",
    "operation": "addition",
    "value": 1
  }
}
```

`/attribute @s sighmonk_summons:max_summons get` reports the current value on a
fresh player as `3.0`.

Gated orders work the same way, with a command reward:

```json
{
  "type": "puffish_skills:command",
  "data": { "command": "summons unlock guard" }
}
```

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Iron's Spells 'n Spellbooks | `1.21.1-3.16` or newer | Required; owns the summons themselves. |
| Curios | 9 or newer | Optional; adds the bracelet and charm slots. |
| Summon Guard | any | Discouraged: it overrides every summon target each tick and conflicts with per-summon orders. |

## Known limits

- Orders only reach Iron's summons and the owned mobs allowed by `compat`; other
  mods' summons are ignored.
- The wheel needs a free mouse cursor, so it closes when a screen opens or the
  mouse is grabbed.
- A summon that leaves the loaded area keeps its order but is not ticked until
  the chunk loads again.
- The cap counts live Iron's summons only.

## Install

Drop `sighmonk_summons-<version>.jar` into the instance's `mods/` folder, together
with Iron's Spells and its own dependencies. See
[Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-summons:build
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
