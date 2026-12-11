---
title: Bounties
description: How placing and collecting work.
sidebar:
  order: 1
---

## Placing

`/bounty set Steve 5k` takes 5000 (plus any placing tax) from you and adds it to Steve's bounty. Add `-anon` to hide your name.

You can't place a bounty when:

- the target is you
- the amount is under `placing.min-amount` or over `placing.max-amount`
- the target would pass `placing.max-total`
- you placed one less than `placing.cooldown-seconds` ago
- the target is online and has `rexbounty.exempt`
- the target is online and shares your IP address, while `anti-abuse.same-ip` is on
- the target is offline and `placing.allow-offline-targets` is off

## Collecting

A bounty is paid when a player kills the target. Deaths with no killing player, such as falling, leave it open.

The kill doesn't collect when:

- the killer lacks `rexbounty.claim`
- the target died in a world listed in `claiming.disabled-worlds`
- the killer and target share an IP address, while `anti-abuse.same-ip` is on
- the killer paid into that bounty, while `anti-abuse.block-contributor-claims` is on

In those cases the bounty stays open and the killer is told why.

## Removing

`/bounty remove Steve` deletes Steve's bounty. It refunds every contributor when `removal.refund-by-default` is on. Add `refund` or `norefund` to choose for one removal.
