---
title: Settings
description: Every section of config.yml.
sidebar:
  order: 1
---

| Section | What it controls |
|---|---|
| `settings` | On or off, `short` or `full` numbers, the money format, the anonymous name, and the size of `/bounty top` |
| `placing` | Minimum and maximum amount, the cap per target, the placing tax, the cooldown, offline targets, and anonymous bounties |
| `claiming` | The claim tax and worlds where kills don't collect |
| `anti-abuse` | The shared IP check and whether contributors can collect |
| `expiry` | Hours before an untouched bounty expires, and whether it is refunded |
| `removal` | Whether `/bounty remove` refunds by default |
| `broadcast` | Server messages for new bounties, kills, and expiry |
| `menu` | The bounty list window |
| `sounds` | Sounds for placing, being targeted, and collecting. Use vanilla keys such as `entity.player.levelup` |
| `messages` | Every text the plugin sends |

## Taxes

The placing tax is charged on top. With `placing.tax-percent: 5`, a 1000 bounty costs the placer 1050, and the target's bounty grows by 1000.

The claim tax comes out of the bounty. With `claiming.tax-percent: 10`, a 1000 bounty pays the killer 900. Tax money goes to nobody.

## Expiry

`expiry.hours` counts from the last time anyone added money. `0` keeps bounties forever. The check runs once a minute.
