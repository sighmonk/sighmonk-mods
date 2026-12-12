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
- Works with **Advancements Reloaded**: that mod swaps the vanilla screen for its own, and this
  mod focuses the screen that actually opened, using the Reloaded API through reflection. A
  screen it does not know still opens, with the tab and the flash but without the scroll.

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
  it: if a future release renames those methods the mod logs a warning and opens the screen
  without focus instead of crashing.

## Install

Drop `sighmonk_advancements-<version>.jar` into the instance's `mods/` folder and into the
server's `mods/` folder. See [Releases](https://github.com/sighmonk/sighmonk-mods/releases/latest)
for the jar.

## Build

```powershell
.\gradlew.bat :sighmonk-advancements:build
```

## Licence

MIT. This module is a derivative of
[Interactive Achievment Messages](https://github.com/alchemyyy/InteractiveAchievmentMessages)
by Alchemyyy, also MIT; see [LICENSE](./LICENSE) and
[THIRD-PARTY-NOTICES.md](./THIRD-PARTY-NOTICES.md). The upstream notice ships inside the
jar at `META-INF/licenses/interactive-achievement-messages-MIT.txt`.
