---
title: Placeholders
description: PlaceholderAPI tokens.
sidebar:
  order: 3
---

PlaceholderAPI has to be installed when RexBounty enables. Restart after adding it.

| Placeholder | Description |
|---|---|
| `%rexbounty_amount%` | The player's bounty, formatted |
| `%rexbounty_amount_raw%` | The player's bounty as a plain number |
| `%rexbounty_has%` | `true` or `false` |
| `%rexbounty_rank%` | Position in the top list, or empty |
| `%rexbounty_contributors%` | How many players paid into the player's bounty |
| `%rexbounty_claimed%` | Bounties the player collected |
| `%rexbounty_earned%` | Money the player collected, formatted. `_raw` for a plain number |
| `%rexbounty_placed%` | Money the player placed, formatted. `_raw` for a plain number |
| `%rexbounty_deaths%` | Times the player was killed for a bounty |
| `%rexbounty_total%` | All open bounties added up. `_raw` for a plain number |
| `%rexbounty_count%` | Number of open bounties |
| `%rexbounty_top_<n>_name%` | Name at position n, or `-` |
| `%rexbounty_top_<n>_amount%` | Amount at position n, or `-`. `_raw` gives `0` when empty |

## Inside config.yml

Messages use `{name}` tokens, listed next to each message. `{prefix}` and `<prefix>` insert `messages.prefix`.
