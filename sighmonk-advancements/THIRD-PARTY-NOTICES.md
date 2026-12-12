# Third-party notices

`sighmonk-advancements` is a derivative of a third-party mod. The MIT notice below is
reproduced in [LICENSE](./LICENSE) and ships inside the jar at
`META-INF/licenses/interactive-achievement-messages-MIT.txt`.

## Interactive Achievment Messages

| Field | Value |
| ----- | ----- |
| Project | [alchemyyy/InteractiveAchievmentMessages](https://github.com/alchemyyy/InteractiveAchievmentMessages) |
| Branch | `1.21.1` |
| Commit | `36f5793bf177f9b07b7a364f1a84a7afe74811b4` |
| Author | Alchemyyy |
| Licence | MIT, `Copyright (c) 2026 Alchemyyy` |

### Derived files

| Upstream (`common/src/main/java/none/alchemy/interactiveachievmentmessages/`) | Here |
| --- | --- |
| `advancement/AdvancementClickHelper.java` | `dev.sighmonk.advancements.AdvancementClickHelper` |
| `advancement/ClientAdvancementNavigator.java` | `dev.sighmonk.advancements.client.AdvancementNavigator` |
| `config/InteractiveAchievmentConfig.java` | `dev.sighmonk.advancements.AdvancementConfig` |
| `mixin/AdvancementAnnouncementMixin.java` | `dev.sighmonk.advancements.mixin.AdvancementTypeMixin` |
| `mixin/PlayerAdvancementsLocalMessageMixin.java` | `dev.sighmonk.advancements.AdvancementChatHandler` |
| `mixin/ScreenClickMixin.java` | `dev.sighmonk.advancements.mixin.ScreenClickMixin` |
| `mixin/AdvancementTabAccessor.java` | `dev.sighmonk.advancements.mixin.AdvancementTabAccessor` |
| `mixin/AdvancementsScreenAccessor.java` | `dev.sighmonk.advancements.mixin.AdvancementsScreenAccessor` |
| `mixin/ClientAdvancementsAccessor.java` | `dev.sighmonk.advancements.mixin.ClientAdvancementsAccessor` |
| `mixin/MinecraftTickMixin.java` | `dev.sighmonk.advancements.client.SighmonkAdvancementsClient` |

### Modifications

- Ported from the multiloader template to a single NeoForge 21.1.268 module.
- Renamed every class, package, mixin and config key; the upstream name, `mod_id`, icon and
  README were not reused.
- The local chat message hook moved from a `PlayerAdvancements` mixin to
  `AdvancementEvent.AdvancementEarnEvent`; the client tick hook moved from a `Minecraft`
  mixin to `ClientTickEvent.Post`.
- New: the server sends the earned advancement id and the advancements screen focuses it,
  switchable in the config.
- Stricter click parsing (`startsWith` instead of `contains`) and a recipe filter on the
  advancement id instead of the translated chat text.

## Non-derivative parts

Everything else in this module, including `README.md`, `neoforge.mods.toml`, the build
scripts and the focus-on-earned feature, is original.
