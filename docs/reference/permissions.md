---
title: Permissions
description: Who can do what.
sidebar:
  order: 2
---

| Permission | Default | Description |
|---|---|---|
| `rexbounty.use` | true | Open the list, and use check, top, and stats |
| `rexbounty.place` | true | Place bounties |
| `rexbounty.claim` | true | Collect bounties with a kill |
| `rexbounty.anonymous` | true | Use `-anon` |
| `rexbounty.exempt` | false | Can't receive a bounty while online |
| `rexbounty.bypass.cooldown` | op | Skip the placing cooldown |
| `rexbounty.bypass.ip` | false | Skip the shared IP check |
| `rexbounty.admin` | op | Remove bounties and reload |

`rexbounty.exempt` is checked only when the target is online, because permissions of offline players can't be read without a permissions plugin hook.
