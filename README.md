<p align="center">
  <img src=".github/icon.png" alt="RexBounty logo" width="128">
</p>

# RexBounty

Player bounties for Paper, Purpur, and Folia. Put Vault money on someone's head with `/bounty set`. Bounties from different players stack, and whoever kills the target collects the whole pot.

<p>
  <img src="https://img.shields.io/badge/Minecraft-1.21%2B-62B47A?style=for-the-badge" alt="Minecraft 1.21+">
  <img src="https://img.shields.io/badge/Java-21-blue?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java 21">
</p>

## Features

- Bounties stack. Every player who adds money is listed, and repeat payments from one player merge
- The killer is paid the whole bounty on a player kill, minus an optional claim tax
- Bounty list menu with player heads, sorted highest first, with pages
- `/bounty top`, `/bounty check`, and lifetime `/bounty stats`
- Anonymous bounties with `-anon`
- Anti-abuse: no self bounties, a shared IP check for placing and collecting, contributors can't collect their own bounty, minimum and maximum amounts, a cap per target, a cooldown, and a placing tax
- Optional expiry with refunds, and admin removal with or without a refund
- Broadcasts for new bounties above a set amount, for kills, and for expiry
- Amounts like `500`, `2.5k`, or `1m`
- PlaceholderAPI placeholders, including a top list
- Folia safe. Data is saved to `plugins/RexBounty/data.yml` after every change, off the main thread

## Requirements

- Java 21
- Paper, Purpur, or Folia 1.21+
- Vault and an economy plugin
- PlaceholderAPI, if you want the placeholders

## Install

1. Put the jar in `plugins/`
2. Restart
3. Edit `plugins/RexBounty/config.yml`
4. Run `/bounty reload`

## Commands

| Command | Permission |
|---|---|
| `/bounty` | `rexbounty.use` (opens the list) |
| `/bounty set <player> <amount> [-anon]` | `rexbounty.place` |
| `/bounty check [player]` | `rexbounty.use` |
| `/bounty top` | `rexbounty.use` |
| `/bounty stats [player]` | `rexbounty.use` |
| `/bounty remove <player> [refund\|norefund]` | `rexbounty.admin` |
| `/bounty reload` | `rexbounty.admin` |

Aliases: `/rexbounty`, `/bounties`, `/rbounty`

## Documentation

The pages in [docs/](docs/index.md) drop into a Starlight site at `src/content/docs/rexbounty/`. Paste `docs/sidebar.mjs` into the site sidebar.

## Build

```
mvn clean package
```

## License

Licensed under the [GNU Affero General Public License v3.0](LICENSE).
