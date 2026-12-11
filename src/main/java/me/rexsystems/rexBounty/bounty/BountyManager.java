package me.rexsystems.rexBounty.bounty;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Holds every open bounty and every player's stats. Safe to call from any region thread.
 * Money is handled by the caller; this class only keeps the books.
 */
public final class BountyManager {

    private final Map<UUID, Bounty> bounties = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerStats> stats = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastPlaced = new ConcurrentHashMap<>();
    private volatile List<Bounty> sorted = List.of();

    public Bounty get(UUID target) {
        return target == null ? null : bounties.get(target);
    }

    public BigDecimal total(UUID target) {
        Bounty bounty = get(target);
        return bounty == null ? BigDecimal.ZERO : bounty.total();
    }

    /**
     * Adds money to the target's bounty, creating it when needed.
     *
     * @return the target's new total
     */
    public BigDecimal add(UUID target, String targetName, UUID contributor, String contributorName,
                          BigDecimal amount, boolean anonymous, long now) {
        Bounty bounty = bounties.compute(target, (id, existing) -> {
            Bounty value = existing == null ? new Bounty(id, targetName, now) : existing;
            value.targetName(targetName);
            value.add(contributor, contributorName, amount, anonymous, now);
            return value;
        });
        stats(contributor, contributorName).addPlaced(amount);
        lastPlaced.put(contributor, now);
        resort();
        return bounty.total();
    }

    /**
     * Removes the bounty in one step, so two kills at the same moment can't both collect it.
     */
    public Bounty remove(UUID target) {
        Bounty removed = target == null ? null : bounties.remove(target);
        if (removed != null) {
            resort();
        }
        return removed;
    }

    /**
     * Puts a removed bounty back, merging with anything placed in the meantime. Stats are not touched.
     */
    public void putBack(Bounty bounty) {
        if (bounty == null || bounty.isEmpty()) {
            return;
        }
        bounties.merge(bounty.target(), bounty, (current, old) -> {
            for (Bounty.Contribution c : old.contributions()) {
                current.add(c.id(), c.name(), c.amount(), c.anonymous(), old.updatedAt());
            }
            return current;
        });
        resort();
    }

    public List<Bounty> expired(long now, long maxAgeMillis) {
        List<Bounty> out = new ArrayList<>();
        if (maxAgeMillis <= 0) {
            return out;
        }
        for (Bounty bounty : bounties.values()) {
            if (now - bounty.updatedAt() >= maxAgeMillis) {
                out.add(bounty);
            }
        }
        return out;
    }

    public long lastPlaced(UUID player) {
        Long value = player == null ? null : lastPlaced.get(player);
        return value == null ? 0L : value;
    }

    public PlayerStats stats(UUID player, String name) {
        PlayerStats value = stats.computeIfAbsent(player, id -> new PlayerStats(id, name));
        value.name(name);
        return value;
    }

    public PlayerStats statsIfPresent(UUID player) {
        return player == null ? null : stats.get(player);
    }

    /**
     * @return open bounties, highest first
     */
    public List<Bounty> sorted() {
        return sorted;
    }

    public List<Bounty> top(int size) {
        List<Bounty> all = sorted;
        return all.subList(0, Math.min(Math.max(0, size), all.size()));
    }

    /**
     * @return 1-based position in the list, or 0 when the player has no bounty
     */
    public int rank(UUID target) {
        List<Bounty> all = sorted;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).target().equals(target)) {
                return i + 1;
            }
        }
        return 0;
    }

    public BigDecimal grandTotal() {
        BigDecimal sum = BigDecimal.ZERO;
        for (Bounty bounty : sorted) {
            sum = sum.add(bounty.total());
        }
        return sum;
    }

    public int count() {
        return bounties.size();
    }

    public Collection<Bounty> all() {
        return List.copyOf(bounties.values());
    }

    public Collection<PlayerStats> allStats() {
        return List.copyOf(stats.values());
    }

    void load(Collection<Bounty> loadedBounties, Collection<PlayerStats> loadedStats) {
        bounties.clear();
        stats.clear();
        for (Bounty bounty : loadedBounties) {
            if (!bounty.isEmpty()) {
                bounties.put(bounty.target(), bounty);
            }
        }
        for (PlayerStats value : loadedStats) {
            stats.put(value.id(), value);
        }
        resort();
    }

    private synchronized void resort() {
        // Totals are read once, so a bounty that grows mid-sort can't break the comparator.
        List<Ranked> list = new ArrayList<>();
        for (Bounty bounty : bounties.values()) {
            list.add(new Ranked(bounty, bounty.total()));
        }
        list.sort(Comparator.comparing(Ranked::total).reversed()
                .thenComparingLong(ranked -> ranked.bounty().createdAt()));
        List<Bounty> out = new ArrayList<>(list.size());
        for (Ranked ranked : list) {
            out.add(ranked.bounty());
        }
        sorted = List.copyOf(out);
    }

    private record Ranked(Bounty bounty, BigDecimal total) {
    }
}
