package me.rexsystems.rexBounty.bounty;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Every contribution placed on one player. Contributions from the same player stack into one entry.
 */
public final class Bounty {

    private final UUID target;
    private volatile String targetName;
    private final Map<UUID, Contribution> contributions = new LinkedHashMap<>();
    private final long createdAt;
    private long updatedAt;

    public Bounty(UUID target, String targetName, long createdAt) {
        this.target = target;
        this.targetName = targetName == null ? "?" : targetName;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public UUID target() {
        return target;
    }

    public String targetName() {
        return targetName;
    }

    public void targetName(String name) {
        if (name != null && !name.isBlank()) {
            this.targetName = name;
        }
    }

    public long createdAt() {
        return createdAt;
    }

    public synchronized long updatedAt() {
        return updatedAt;
    }

    public synchronized void add(UUID contributor, String name, BigDecimal amount, boolean anonymous, long now) {
        if (contributor == null || amount == null || amount.signum() <= 0) {
            return;
        }
        Contribution previous = contributions.get(contributor);
        if (previous == null) {
            contributions.put(contributor, new Contribution(contributor, name, amount, anonymous));
        } else {
            contributions.put(contributor, new Contribution(contributor, name, previous.amount().add(amount),
                    previous.anonymous() && anonymous));
        }
        updatedAt = Math.max(updatedAt, now);
    }

    /**
     * Used when loading saved data, so the stored time is kept.
     */
    synchronized void restore(Contribution contribution, long updated) {
        contributions.put(contribution.id(), contribution);
        updatedAt = Math.max(updatedAt, updated);
    }

    public synchronized BigDecimal total() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Contribution contribution : contributions.values()) {
            sum = sum.add(contribution.amount());
        }
        return sum;
    }

    public synchronized boolean contributed(UUID player) {
        return player != null && contributions.containsKey(player);
    }

    public synchronized List<Contribution> contributions() {
        return new ArrayList<>(contributions.values());
    }

    public synchronized int contributorCount() {
        return contributions.size();
    }

    public synchronized boolean isEmpty() {
        return contributions.isEmpty();
    }

    public record Contribution(UUID id, String name, BigDecimal amount, boolean anonymous) {

        public String displayName(String anonymousName) {
            return anonymous ? anonymousName : (name == null ? "?" : name);
        }
    }
}
