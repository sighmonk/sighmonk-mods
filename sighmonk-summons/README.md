# Sighmonk Summons

Player orders for Iron's Spells summons: `/summons` commands, the radial order
wheel on `V`, the roster on `Alt+V`, and per-player settings.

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
