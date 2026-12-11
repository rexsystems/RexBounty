---
title: RexBounty
description: Player bounties paid in Vault money for Paper, Purpur, and Folia.
---

RexBounty lets players put money on another player's head. Money from different players stacks into one bounty, and the next player to kill the target collects all of it.

Messages use MiniMessage. Legacy `&` codes, `&#RRGGBB`, and `#RRGGBB` also work.

## Files

```
plugins/RexBounty/
  config.yml
  data.yml
```

`data.yml` holds open bounties and lifetime stats. It is rewritten after every change and when the server stops.

A reload that adds missing keys writes `config.yml.bak.<timestamp>` first. Values you already set stay as they are.

## Next

- [Installation](/rexbounty/getting-started/installation/)
- [Settings](/rexbounty/configuration/overview/)
- [Bounties](/rexbounty/guides/bounties/)
