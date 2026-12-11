package me.rexsystems.rexBounty.bounty;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BountyManagerTest {

    private static final UUID TARGET = UUID.randomUUID();
    private static final UUID OTHER = UUID.randomUUID();
    private static final UUID ALICE = UUID.randomUUID();
    private static final UUID BOB = UUID.randomUUID();

    @Test
    void contributionsStackPerPlayer() {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("100"), false, 1L);
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("50"), false, 2L);
        BigDecimal total = manager.add(TARGET, "Target", BOB, "Bob", new BigDecimal("25"), true, 3L);

        assertEquals(new BigDecimal("175"), total);
        Bounty bounty = manager.get(TARGET);
        assertEquals(2, bounty.contributorCount());
        assertTrue(bounty.contributed(ALICE));
        assertFalse(bounty.contributed(OTHER));
        assertEquals(new BigDecimal("150"), manager.statsIfPresent(ALICE).placed());
    }

    @Test
    void removeHappensOnce() {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("100"), false, 1L);
        assertNotNull(manager.remove(TARGET));
        assertNull(manager.remove(TARGET));
        assertEquals(0, manager.count());
    }

    @Test
    void topIsSortedHighestFirst() {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("100"), false, 1L);
        manager.add(OTHER, "Other", ALICE, "Alice", new BigDecimal("300"), false, 2L);
        List<Bounty> top = manager.top(10);
        assertEquals(OTHER, top.get(0).target());
        assertEquals(1, manager.rank(OTHER));
        assertEquals(2, manager.rank(TARGET));
        assertEquals(0, manager.rank(BOB));
        assertEquals(new BigDecimal("400"), manager.grandTotal());
    }

    @Test
    void putBackMergesWithNewMoney() {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("100"), false, 1L);
        Bounty taken = manager.remove(TARGET);
        manager.add(TARGET, "Target", BOB, "Bob", new BigDecimal("40"), false, 2L);
        manager.putBack(taken);
        assertEquals(new BigDecimal("140"), manager.total(TARGET));
        assertEquals(new BigDecimal("100"), manager.statsIfPresent(ALICE).placed());
    }

    @Test
    void expiryUsesLastUpdate() {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("100"), false, 1_000L);
        manager.add(OTHER, "Other", ALICE, "Alice", new BigDecimal("100"), false, 9_000L);
        List<Bounty> expired = manager.expired(10_000L, 5_000L);
        assertEquals(1, expired.size());
        assertEquals(TARGET, expired.get(0).target());
        assertTrue(manager.expired(10_000L, 0L).isEmpty());
    }

    @Test
    void storeRoundTrips(@TempDir File dir) {
        BountyManager manager = new BountyManager();
        manager.add(TARGET, "Target", ALICE, "Alice", new BigDecimal("123.45"), false, 1L);
        manager.add(TARGET, "Target", BOB, "Bob", new BigDecimal("10"), true, 2L);
        manager.stats(BOB, "Bob").addClaim(new BigDecimal("50"));
        manager.stats(TARGET, "Target").addDeath();

        BountyStore store = new BountyStore(new File(dir, "data.yml"), Logger.getAnonymousLogger());
        store.save(manager);

        BountyManager loaded = new BountyManager();
        store.load(loaded);
        Bounty bounty = loaded.get(TARGET);
        assertNotNull(bounty);
        assertEquals(0, new BigDecimal("133.45").compareTo(bounty.total()));
        assertEquals(2L, bounty.updatedAt());
        assertTrue(bounty.contributions().stream().anyMatch(c -> c.id().equals(BOB) && c.anonymous()));
        assertEquals(1, loaded.statsIfPresent(BOB).claimed());
        assertEquals(1, loaded.statsIfPresent(TARGET).deaths());
    }
}
