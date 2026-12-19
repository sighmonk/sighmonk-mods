# Sighmonk Tokens

Two quest-currency items that spend Pufferfish Skills points into a single tree at
a time: a **skill token** that opens any class or subclass the player has, and a
**dragon token** that only spends into the Draconic Legacy tree.

## Items

| Item | Use |
| ---- | --- |
| `sighmonk_tokens:skill_token` | Spends into any eligible class or subclass tree. |
| `sighmonk_tokens:dragon_token` | Spends only into the categories listed under `dragon_token_listed`. |

Both are RARE, stack to 64 and are listed in the Ingredients creative tab. A
shapeless recipe turns one dragon token into one skill token; nothing converts the
other way.

Right-click either item to open the **Spend Tokens** screen. Hovering a token
spells out what it does: the skill token pays one point per token into any
unlocked tree, the dragon token says it spends only in Draconic Legacy. Both
tooltip lines come from `assets/sighmonk_tokens/lang/en_us.json`.

## The token screen

- It lists every eligible category as `name (points left / capacity)`, where the
  capacity is the points left plus the room under the tree's limit, or `(full)`
  when no more points fit.
- Click a row to select it, drag the slider to pick how many points to allocate and
  press **Allocate**.
- The server re-checks the held stack, the category, the token type and the room;
  only then are the points added and the stack shrunk, and a successful allocation
  closes the screen.
- In creative the token is not consumed.
- Points are booked under the source `sighmonk_tokens:skill_token`.

## Eligibility

`config/sighmonk_tokens.json` is written with defaults on the first run and decides
which categories a token may reach:

| Key | Default | Meaning |
| --- | ------- | ------- |
| `always_listed` | `["puffish_skills:base"]` | Categories a skill token always reaches. |
| `hidden` | `[]` | Categories no token reaches. |
| `dragon_token_listed` | `["puffish_skills:dragon"]` | Categories only a dragon token reaches; a skill token is refused for all of them. |
| `tag_templates` | `["sighmonk_class_%s", "sighmonk_tree_%s"]` | Player tags that unlock a category for a skill token; `%s` is the category path. |

Rules, in order:

1. `hidden` blocks the category for both tokens.
2. A `dragon_token_listed` category accepts a dragon token and refuses a skill token.
3. Everything else refuses a dragon token.
4. `always_listed` accepts a skill token.
5. A skill token also reaches a category when the player carries
   `sighmonk_class_<path>` or `sighmonk_tree_<path>`.

Ids without a namespace are read as `puffish_skills:<id>`. Broken or missing entries
fall back to the defaults and are logged.

## Room and limits

The room left in a tree is read from the Pufferfish category config:
`config/puffish_skills/categories/<path>/category.json` and its
`spent_points_limit`. This is not the same as "points I can still spend": a player
who spent the starting point but has most of the tree left to buy still has room.

When the config cannot be read, the screen shows the points left without a cap, and
the last check before points are handed out is a silent add-and-remove: if that
does not raise the points left, the tree is at its limit and nothing is spent.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |
| Pufferfish's Skills | 0.19.2 or newer | Required. |

There is no command and no keybind.

## Known limits

- A token only knows about categories Pufferfish reports and only reads limits from
  `puffish_skills` category configs; other namespaces show an unknown cap and rely
  on the silent-limit check.
- Points are added to the tree's pool, not to a node, so the player still picks the
  node in the Pufferfish screen.
- The token screen is slotless and does not pause the game.

## Install

Drop `sighmonk_tokens-<version>.jar` into the instance's `mods/` folder, next to
Pufferfish's Skills. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest) for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-tokens:build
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
