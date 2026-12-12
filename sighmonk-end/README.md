# Sighmonk End

Four Dragon Crystal blocks and the ritual that brings back the Ender Dragon
Reborn. One crystal of each colour placed on the ritual anchors closes the exit
portal, wakes the towers and summons the final boss.

## The crystals

| Item / block | Colour |
| ------------ | ------ |
| `sighmonk_end:dragon_crystal_red` | red |
| `sighmonk_end:dragon_crystal_green` | green |
| `sighmonk_end:dragon_crystal_blue` | blue |
| `sighmonk_end:dragon_crystal_purple` | purple |

All four are EPIC, fire resistant and place like any block. Each block has no
collision, emits light level 15, uses the glass sound, drops itself when mined and
is pickaxe-mineable. A block entity renders the vanilla end crystal model tinted in
its colour: the crystal bobs, spins and is wrapped in a thin coloured beam that
runs the full build height of the dimension. Coloured dust rises from the block
and an end rod particle appears now and then. Each colour carries a different
hint in its tooltip - resurrection, summoning, rebirth and revival.

## Placement

- Outside the End the block is decorative and holds anywhere.
- In the End it only holds when the block underneath is **bedrock or obsidian**.
  Anything else is removed right after placement, the item is dropped and the
  placer gets a chat message.

## The ritual

The ritual runs only in the End, and only on the exit portal at `x=0, z=0`.

1. **Anchors.** The Better End Island central tower carries four obsidian pedestals at
   radius 8 from the portal centre, one on each cardinal axis (north `0,-8`, east
   `8,0`, south `0,8`, west `-8,0`). The pedestal surface sits 12 blocks above the
   exit portal and the crystal slot is the air block on top of it, 13 above the
   portal; a crystal within one block of a slot still counts, so aiming at the
   pedestal is enough. Place one crystal of each colour on a pedestal. Every
   accepted placement reports how many of the four colours are in place and which
   are still missing; a crystal anywhere else in the arena, including the bedrock
   floor of the tower, is refused with its own message.
2. **Start.** When four anchors hold four different colours and the checks
   below pass, the exit portal blocks are removed, a beam crystal appears on each
   anchor and the preparation stage begins.
3. **Prepare.** Five seconds of dragon growls over the portal.
4. **Towers.** One end crystal appears on top of each obsidian spike every two
   seconds, and the anchor beams follow the tower being built.
5. **Summon.** The beams turn to the spawn point above the island and Ender Dragon
   Reborn is spawned through Fiw Bosses. The four placed crystals are consumed,
   everyone within 64 blocks of the spawn gets the vanilla
   `end/respawn_dragon` advancement, and the ritual state is cleared.

The anchors are read from the world every second as well as on every placement,
so a state change can never be missed. Every branch answers in chat: a wrong
support, a crystal outside the arena, four crystals that are not four anchor
colours, an incomplete set, a running ritual, a live boss, a missing exit portal
and a first dragon still alive all have their own message. `logs/latest.log` gets
one line per placement, per anchor scan that changed the state, one line per
chosen anchor when the ritual starts (position, colour and pedestal slot) and per
ritual stage, always with the portal height, the crystal count and the colours
found.

The start is refused, with a chat message and no crystal consumed, when:

- a ritual is already running,
- a reborn boss is already alive,
- the vanilla dragon has not been defeated in this world yet,
- four crystals of all colours are placed but not all of them sit on the anchors,
- the exit portal cannot be found at `x=0, z=0` (searched from y 40 to y 100,
  then a 5x5 column from y 20 to y 160 before giving up).

### Tiers

The ritual tier is stored per world in the `sighmonk_end_ritual` saved data of the
End. The first ritual runs tier 1. Every reborn death raises the tier by one, up
to 12, and the next ritual spawns the Fiw Bosses variant
`tier_2` to `tier_12`; tier 1 uses the plain definition. The mod only picks the
variant, the stats come from the boss definition.

### Interruption and recovery

- Breaking a placed crystal, or losing it during the ritual, aborts the ritual:
  the portal reopens and every entity the ritual spawned is removed. The
  remaining crystals stay in place, so the ritual can be retried after the broken
  one is replaced.
- If the boss command fails to produce an entity, the ritual aborts the same way.
- If the world is saved mid-ritual and loaded without a boss alive, the portal is
  reopened and the ritual state cleared.
- When the reborn dragon dies, the exit portal reopens and the tier is raised.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Fiw Bosses | supplies `sighmonk_ender_dragon_reborn` | Soft dependency, read through reflection and the `boss` command. Without the boss definition the ritual aborts and reopens the portal. |

There is no config file, command or keybind.

## Known limits

- The ritual spawns and drives Ender Dragon Reborn, it does not define it; health,
  phases, attacks and loot live in Fiw Bosses.
- Only one ritual at a time and only on the main exit portal; crystals placed
  elsewhere in the End are decorative and cannot start it.
- The tier counter is a property of the world, not of a player or team.

## Install

Drop `sighmonk_end-<version>.jar` into the instance's `mods/` folder, next to the
matching NeoForge and Fiw Bosses builds. See
[Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-end:build
```

## Licence

All rights reserved.
