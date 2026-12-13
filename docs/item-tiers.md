# Item rarity tiers

Item name colour is a power signal, so every item these modules register takes
its `Rarity` from this page instead of from a literal written when the module was
new. The colour of a name is only ever the vanilla rarity colour — no lang file
carries a `§` code and no tooltip fakes one.

## What a tier means

A tier describes **when the pack hands the item over**, not how strong it is. A
weak item earned at the end of the ritual chain still outranks a strong one sold
in the first village, because the colour answers "how far am I?".

| Tier | Colour | Acquisition stage |
| ---- | ------ | ----------------- |
| `COMMON` | white | Available in the first hour, or an admin tool that never enters the survival economy. |
| `UNCOMMON` | yellow | Crafted from early materials or an early quest reward; no boss and no class commitment. |
| `RARE` | aqua | Behind a class commitment, a mid-game quest chain or a boss. The player worked for it. |
| `EPIC` | light purple | A unique, one-per-run reward at the end of a ritual chain, or the signature item of a maxed class. |

Only the ritual endgame and the signature grimoires are `EPIC`; if a new item
wants `EPIC`, either the ritual chain grows or the item is not `EPIC`.

Signature grimoires are crafted from 4 Dragonskin, 2 Arcane Essence, 1 Blood
Rune, 1 school rune and a Ruined Book. Dragonskin only drops from the Ender
Dragon, so a survival copy is reachable only after the first dragon; the
`sighmonk_spells_gear:items` creative tab keeps them available to admins.

## Where the rarity lives

Each module keeps its item rarities as constants in the file that registers the
items, next to the single `Item.Properties().rarity(...)` call:

| Module | File |
| ------ | ---- |
| `sighmonk-tokens` | `sighmonk-tokens/src/main/java/dev/sighmonk/tokens/ModItems.java` |
| `sighmonk-summons` | `sighmonk-summons/src/main/java/dev/sighmonk/summons/ModItems.java` |
| `sighmonk-spells-gear` | `sighmonk-spells-gear/src/main/java/dev/sighmonk/spellsgear/gear/ModItems.java` |
| `sighmonk-bosses` | `sighmonk-bosses/src/main/java/dev/sighmonk/bosses/end/ModItems.java` |
| `sighmonk-bosses` | `sighmonk-bosses/src/main/java/dev/sighmonk/bosses/ModEntities.java` |

`sighmonk-core` registers no items. The spell rarities in
`sighmonk-spells-gear` are Iron's Spells' mana-cost tiers, not name colours, and are
not part of this page.

## The tier list

| Item | Module | Tier |
| ---- | ------ | ---- |
| `sighmonk_tokens:skill_token` | sighmonk-tokens | `RARE` |
| `sighmonk_tokens:dragon_token` | sighmonk-tokens | `RARE` |
| `sighmonk_summons:control_bracelet` | sighmonk-summons | `RARE` |
| `sighmonk_spells_gear:fighter_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:artillery_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:juggernaut_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:skirmisher_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:gunner_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:marksman_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:spellslinger_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_spells_gear:archmage_grimoire` | sighmonk-spells-gear | `EPIC` |
| `sighmonk_bosses:dragon_crystal_red` | sighmonk-bosses | `EPIC` |
| `sighmonk_bosses:dragon_crystal_green` | sighmonk-bosses | `EPIC` |
| `sighmonk_bosses:dragon_crystal_blue` | sighmonk-bosses | `EPIC` |
| `sighmonk_bosses:dragon_crystal_purple` | sighmonk-bosses | `EPIC` |
| `sighmonk_bosses:green_boss_spawn_egg` | sighmonk-bosses | `COMMON` |
| `sighmonk_bosses:blue_boss_spawn_egg` | sighmonk-bosses | `COMMON` |
| `sighmonk_bosses:red_boss_spawn_egg` | sighmonk-bosses | `COMMON` |
| `sighmonk_bosses:purple_boss_spawn_egg` | sighmonk-bosses | `COMMON` |

The skill token is a quest reward and the currency of the whole skill system, and
the bracelet is a Summoner's class item: both are `RARE`, not white or yellow.
Boss spawn eggs are admin tools the pack never drops, so they are the one
`COMMON` group and carry no survival meaning.

## Pack-side items

These are registered by the modpack in `C:\path\to\sighmonk-modpack`, not here, and
are listed so the palette has one owner. The pack registers them at the default
rarity today, so they need a matching KubeJS change in that repository before the
colours agree.

| Item | Target tier | Why |
| ---- | ----------- | --- |
| `kubejs:apocalypse_sigil_*` (4) | `UNCOMMON` | Crafted ritual component, no boss killed yet. |
| `kubejs:apocalypse_core_*` (4) | `RARE` | Dropped by the apocalypse boss, before the Dragon Crystal. |
| `sighmonk:skill_reset` | `RARE` | Quest reward that undoes a class commitment. |

## Adding an item

1. Pick the tier from the acquisition stage, not from the stats.
2. Add a `private static final Rarity` constant next to the registration call.
3. Add the item to the tier list on this page in the same pull request.
