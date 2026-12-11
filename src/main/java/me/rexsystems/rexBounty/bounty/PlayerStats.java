package me.rexsystems.rexBounty.bounty;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Lifetime numbers for one player: what they placed, what they collected, and how often they were collected on.
 */
public final class PlayerStats {

    private final UUID id;
    private String name;
    private int claimed;
    private BigDecimal earned = BigDecimal.ZERO;
    private BigDecimal placed = BigDecimal.ZERO;
    private int deaths;

    public PlayerStats(UUID id, String name) {
        this.id = id;
        this.name = name == null ? "?" : name;
    }

    public UUID id() {
        return id;
    }

    public synchronized String name() {
        return name;
    }

    public synchronized void name(String value) {
        if (value != null && !value.isBlank()) {
            this.name = value;
        }
    }

    public synchronized int claimed() {
        return claimed;
    }

    public synchronized BigDecimal earned() {
        return earned;
    }

    public synchronized BigDecimal placed() {
        return placed;
    }

    public synchronized int deaths() {
        return deaths;
    }

    public synchronized void addClaim(BigDecimal payout) {
        claimed++;
        earned = earned.add(payout == null ? BigDecimal.ZERO : payout);
    }

    public synchronized void addPlaced(BigDecimal amount) {
        placed = placed.add(amount == null ? BigDecimal.ZERO : amount);
    }

    public synchronized void addDeath() {
        deaths++;
    }

    synchronized void restore(int claimed, BigDecimal earned, BigDecimal placed, int deaths) {
        this.claimed = Math.max(0, claimed);
        this.earned = earned == null ? BigDecimal.ZERO : earned;
        this.placed = placed == null ? BigDecimal.ZERO : placed;
        this.deaths = Math.max(0, deaths);
    }
}
