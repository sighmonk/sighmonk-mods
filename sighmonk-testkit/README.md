# Sighmonk Testkit

A client-only, dev-only NeoForge mod that lets a script or an agent drive a
running client over a loopback HTTP API: send commands as the local player, read
chat, open screens, take screenshots, create or load a world and quit cleanly.
It adds no gameplay content and never runs a listener unless enabled.

The jar is attached to every GitHub release and uploaded as the `testkit-jar` CI
artifact. It is never published to Modrinth or CurseForge and is not needed by
normal players, so it is not part of the player pack.

## Requirements

| Dependency | Version | Notes |
| ---------- | ------- | ----- |
| Minecraft | 1.21.1 | Client only. |
| NeoForge | 21.1.268 or newer | |
| Java | 21 | Bytecode target; Gradle itself runs on Java 25. |
| Pufferfish's Skills | 0.19.2 or newer | Optional; only needed for `/screen/skills`. |

## Install

Download `sighmonk_testkit-<version>.jar` from the
[latest release](https://github.com/sighmonk/sighmonk-mods/releases/latest) and
put it in the client instance's `mods/` folder:

```powershell
gh release download --repo sighmonk/sighmonk-mods -p 'sighmonk_testkit-*.jar'
```

Development builds are uploaded on every CI run as the `testkit-jar` artifact:

```powershell
$run = gh run list --workflow ci.yml --branch main --limit 1 --json databaseId --jq '.[0].databaseId'
gh run download $run -n testkit-jar
```

## Enable

Create `<gameDir>/config/sighmonk-testkit.toml`:

```toml
enabled = true
# optional, defaults to 25560
port = 25560
# optional, otherwise a random token is generated on each start
token = "change-me"
```

The switch and options can also be set as JVM system properties, which take
precedence over the config file:

| Property | Meaning |
| -------- | ------- |
| `sighmonk.testkit` | `true` or `false`; overrides `enabled` from the file. |
| `sighmonk.testkit.port` | Listening port, `1` to `65535`; overrides `port`. |
| `sighmonk.testkit.token` | Fixed auth token; overrides `token`. |

Precedence is system property, then config file, then default/off.
`-Dsighmonk.testkit=false` disables the listener even when the file says
`enabled = true`. Without the file and without the property the mod logs
`HTTP control is disabled` and opens no listener.

For a dev run:

```powershell
.\gradlew.bat :sighmonk-testkit:runClient -PsighmonkTestkit=true
```

`-Psighmonk.testkit=true`, `-Psighmonk.testkit.port=...` and
`-Psighmonk.testkit.token=...` pass the same values to the dev client.

## Loopback and token

The listener binds `127.0.0.1:25560` by default, never a LAN address. Every
request needs `Authorization: Bearer <token>` or `X-Testkit-Token: <token>`; a
missing or wrong token gets `401`. The token comes from
`-Dsighmonk.testkit.token=...`, then the file's `token`, otherwise a random one
per start. The resolved token is written to `<gameDir>/testkit.token` and never
logged; never print or commit it.

## Endpoints

All answers are JSON unless noted; errors are
`{"ok":false,"error":"..."}` with `400`, `401`, `404`, `405`, `409`, `413`,
`500` or `504` as appropriate.

| Method and path | Input | Answer |
| --- | --- | --- |
| `GET /health` | — | `{"ok":true,"mod":"sighmonk_testkit","thread":"..."}` |
| `POST /command` | Plain command text or `{"command":"..."}`; leading `/` optional | `{"ok":true,"command":"..."}`. Runs as the local player, `409` until a world is loaded. |
| `GET /chat` | Optional `?since=<index>` | `{"ok":true,"messages":[{"index":1,"text":"...","system":false}],"last":1}` for received chat since that index (last 200 kept). |
| `POST /screen <id>` | `/screen/advancements`, `/screen/skills`, optional `?category=base` or `/screen/skills/base`; JSON `{"id":"skills","category":"base"}` also accepted | `{"ok":true,"screen":"skills","class":"..."}`. `advancements` opens Advancements Reloaded's screen when installed, the vanilla `AdvancementsScreen` otherwise. `skills` needs Pufferfish's Skills; `404` unknown id, `409` no world or mod missing. |
| `GET /screens` | — | `{"ok":true,"available":["advancements","skills"],"current":"skills","currentClass":"...","inWorld":true,"ready":true,"world":"..."}` (`current`/`currentClass`/`world` are `null` when absent). Wait for `ready:true` before world changes. |
| `GET /screenshot` | — | `image/png` bytes of the current main framebuffer. |
| `POST /world new\|load <name>` | `/world/new/<name>`, `/world/load/<name>`, body `new <name>` or JSON `{"action":"new","name":"..."}` | `{"ok":true,"action":"new","name":"..."}`. `new` refuses an existing save (`409`), `load` needs one (`404`); names match `[A-Za-z0-9 _.-]{1,64}` and may not contain `..`. Reloading from inside a world disconnects to the title first. |
| `POST /quit` | — | `{"ok":true}`, then the client stops cleanly. |

The full agent workflow and the pack's `agent-testkit.ps1` wrapper are in
[sighmonk-mods AGENTS.md](../AGENTS.md#agent-tooling) and the pack's
`docs/agent-testing.md`.

## Build

```powershell
.\gradlew.bat :sighmonk-testkit:build
```

The jar lands in `sighmonk-testkit/build/libs/sighmonk_testkit-<version>.jar`.

## Content Disclosures

- **AI-generated or assisted code:** Parts of the code were written with the
  help of generative AI.
- **Icons and images:** No generated images are shipped; the mod has no icons.

## Licence

All rights reserved; [LICENSE](../LICENSE) has the full text. The testkit is a
dev tool and is not uploaded to the storefronts.
