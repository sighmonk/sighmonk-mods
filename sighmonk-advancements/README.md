# Sighmonk Advancements

Makes advancement announcements in chat clickable and opens the advancements screen on
the advancement they announce. Opening the screen also focuses the last earned
advancement, so a player who just earned something lands on it instead of on whatever tab
they looked at last.

## What it does

- An announcement in chat — the vanilla broadcast or the local line this mod adds — is
  clickable. Clicking opens the advancements screen on that advancement: the right tab is
  selected, the entry is scrolled into view and flashes briefly.
- When the player opens the advancements screen themselves, it focuses the last earned
  advancement the same way. The mod never opens the screen by itself.
- Advancements that would only show a toast get a local chat line, so they are clickable
  too.
- Hidden advancements and recipe advancements stay out of chat.
- Works with **Advancements Reloaded**: when that mod is installed the click opens Reloaded's own
  screen, built by reflection so the layout matches the rest of the game, and focuses it through
  the Reloaded API. Without Reloaded the vanilla screen opens and focuses the same way.
- An announcement for an advancement this client does not know — for example another player's
  advancement from a datapack this client lacks — opens the matching tab and shows a short
  "not visible to you" hint instead of scrolling to a node that is not there.

## Config

`config/sighmonk_advancements.json` is written with defaults on the first run:

| Key | Default | Meaning |
| --- | ------- | ------- |
| `show_all_in_local_chat` | `true` | Adds a local chat line for advancements that would only show a toast. |
| `focus_last_earned_on_open` | `true` | Focuses the last earned advancement when the advancements screen opens. `false` restores vanilla behaviour. |
| `flash_ticks` | `160` | How long the focused entry flashes, in ticks. |

Broken or missing keys fall back to the defaults and are logged.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | |
| NeoForge | 21.1.268 or newer | |

There are no mod dependencies, no keybinds and no player-facing commands.

**The mod must be installed on the server as well as the client.** The click action is
attached to the announcement where the announcement is built, which is the server; a
client-only install has nothing to click. The screen work itself is client-side, so a
server-side-only install does nothing visible.

## Known limits

- The flash is a visual effect on the entry's completion bar, not a highlight frame.
- The scroll centres the tab on the entry's coordinates, not on the entry's own bounds.
- Screens that replace the advancements UI without implementing `ClientAdvancements.Listener`
  cannot be focused; the click then only opens them.
- Advancements Reloaded is reached by reflection on purpose, so no mixin or hard dependency on
  it: if a future release renames its class, constructor or methods the mod logs a warning and
  opens the vanilla screen without focus instead of crashing.

## Install

Drop `sighmonk_advancements-<version>.jar` into the instance's `mods/` folder and into the
server's `mods/` folder. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest)
for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-advancements:build
```

## Content Disclosures

- **AI-generated or assisted code:** Parts of the code were written with the
  help of generative AI.
- **Icons and images:** The icons are SVGs made by hand and pixelated
  algorithmically. No generative AI was used to generate these icons or any
  other images.

## Licence

All rights reserved for the module's own code; the files derived from
[Interactive Achievment Messages](https://github.com/alchemyyy/InteractiveAchievmentMessages)
by Alchemyyy stay MIT. [LICENSE](../LICENSE) has the repository-wide terms and the
permission to ship the jar in the Sighmonk modpack, while [LICENSE](./LICENSE) and
[THIRD-PARTY-NOTICES.md](./THIRD-PARTY-NOTICES.md) reproduce the upstream notice and
list the derived files. That notice also ships inside the jar at
`META-INF/licenses/interactive-achievement-messages-MIT.txt`.
