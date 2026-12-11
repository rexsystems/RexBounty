package me.rexsystems.rexBounty.bounty;

import me.rexsystems.rexBounty.RexBounty;
import me.rexsystems.rexBounty.config.Settings;
import me.rexsystems.rexBounty.config.SoundSpec;
import me.rexsystems.rexBounty.economy.VaultHook;
import me.rexsystems.rexBounty.util.MessageService;
import me.rexsystems.rexBounty.util.Money;
import me.rexsystems.rexBounty.util.SchedulerUtils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * The rules for placing, collecting, removing, and expiring bounties, with the money and the messages.
 */
public final class BountyService {

    private final RexBounty plugin;
    private final BountyManager manager;
    private final BountyStore store;

    public BountyService(RexBounty plugin, BountyManager manager, BountyStore store) {
        this.plugin = plugin;
        this.manager = manager;
        this.store = store;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    // ---------------------------------------------------------------- placing

    public void place(Player placer, OfflinePlayer target, String amountInput, boolean anonymous) {
        Settings s = settings();
        if (!s.enabled()) {
            send(placer, "disabled", Map.of());
            return;
        }
        if (!VaultHook.available()) {
            send(placer, "economy-missing", Map.of());
            return;
        }
        String targetName = target.getName() == null ? "?" : target.getName();
        if (target.getUniqueId().equals(placer.getUniqueId())) {
            send(placer, "self", Map.of());
            return;
        }
        Player online = target.getPlayer();
        if (online == null && !s.allowOfflineTargets()) {
            send(placer, "target-offline", Map.of("player", targetName));
            return;
        }
        if (online != null && online.hasPermission("rexbounty.exempt")) {
            send(placer, "exempt", Map.of("player", targetName));
            return;
        }
        if (online != null && s.sameIpCheck() && !placer.hasPermission("rexbounty.bypass.ip") && sameAddress(placer, online)) {
            send(placer, "same-ip", Map.of("player", targetName));
            return;
        }
        if (anonymous && (!s.allowAnonymous() || !placer.hasPermission("rexbounty.anonymous"))) {
            send(placer, "anonymous-not-allowed", Map.of());
            return;
        }

        BigDecimal amount = Money.parse(amountInput);
        if (amount == null) {
            send(placer, "invalid-amount", Map.of("input", amountInput == null ? "" : amountInput));
            return;
        }
        if (amount.compareTo(s.minAmount()) < 0) {
            send(placer, "too-low", Map.of("min", s.money(s.minAmount())));
            return;
        }
        if (s.maxAmount().signum() > 0 && amount.compareTo(s.maxAmount()) > 0) {
            send(placer, "too-high", Map.of("max", s.money(s.maxAmount())));
            return;
        }
        if (s.maxTotal().signum() > 0) {
            BigDecimal current = manager.total(target.getUniqueId());
            if (current.add(amount).compareTo(s.maxTotal()) > 0) {
                BigDecimal left = s.maxTotal().subtract(current).max(BigDecimal.ZERO);
                send(placer, "total-too-high", Map.of(
                        "player", targetName,
                        "max", s.money(s.maxTotal()),
                        "left", s.money(left)));
                return;
            }
        }

        long now = System.currentTimeMillis();
        if (s.placeCooldownSeconds() > 0 && !placer.hasPermission("rexbounty.bypass.cooldown")) {
            long waitMillis = manager.lastPlaced(placer.getUniqueId()) + TimeUnit.SECONDS.toMillis(s.placeCooldownSeconds()) - now;
            if (waitMillis > 0) {
                send(placer, "cooldown", Map.of("seconds", String.valueOf((waitMillis + 999) / 1000)));
                return;
            }
        }

        BigDecimal tax = Money.tax(amount, s.placeTaxPercent());
        BigDecimal cost = amount.add(tax);
        if (!VaultHook.withdraw(placer, cost)) {
            send(placer, "not-enough-money", Map.of("cost", s.money(cost)));
            return;
        }

        BigDecimal total = manager.add(target.getUniqueId(), targetName, placer.getUniqueId(), placer.getName(),
                amount, anonymous, now);
        saveLater();

        String placerName = anonymous ? s.anonymousName() : placer.getName();
        Map<String, String> values = new LinkedHashMap<>();
        values.put("placer", placerName);
        values.put("target", targetName);
        values.put("amount", s.money(amount));
        values.put("total", s.money(total));
        values.put("tax", s.money(tax));
        values.put("cost", s.money(cost));

        send(placer, tax.signum() > 0 ? "placed-tax" : "placed", values);
        playSound(placer, "place");

        if (online != null && s.notifyTarget()) {
            send(online, "targeted", values);
            playSound(online, "targeted");
        }
        if (s.broadcastPlace() && amount.compareTo(s.broadcastPlaceMin()) >= 0) {
            broadcast("broadcast-place", values, placer, online);
        }
    }

    // ---------------------------------------------------------------- claiming

    /**
     * Called on the victim's thread when a player kills another player.
     */
    public void claim(Player victim, Player killer) {
        Settings s = settings();
        if (!s.enabled() || killer == null || victim == null || killer.getUniqueId().equals(victim.getUniqueId())) {
            return;
        }
        Bounty bounty = manager.get(victim.getUniqueId());
        if (bounty == null) {
            return;
        }
        Map<String, String> values = new LinkedHashMap<>();
        values.put("killer", killer.getName());
        values.put("target", victim.getName());

        if (!killer.hasPermission("rexbounty.claim")) {
            return;
        }
        if (s.worldDisabled(victim.getWorld().getName())) {
            send(killer, "claim-world", values);
            return;
        }
        if (s.sameIpCheck() && !killer.hasPermission("rexbounty.bypass.ip") && sameAddress(killer, victim)) {
            send(killer, "claim-blocked-ip", values);
            return;
        }
        if (s.blockContributorClaims() && bounty.contributed(killer.getUniqueId())) {
            send(killer, "claim-blocked-contributor", values);
            return;
        }
        if (!VaultHook.available()) {
            send(killer, "claim-failed", values);
            return;
        }

        Bounty taken = manager.remove(victim.getUniqueId());
        if (taken == null) {
            return; // someone else collected it in the same tick
        }
        BigDecimal total = taken.total();
        BigDecimal payout = Money.afterTax(total, s.claimTaxPercent());
        if (!VaultHook.deposit(killer, payout)) {
            // Put it back so the money isn't lost.
            manager.putBack(taken);
            send(killer, "claim-failed", values);
            saveLater();
            return;
        }
        manager.stats(killer.getUniqueId(), killer.getName()).addClaim(payout);
        manager.stats(victim.getUniqueId(), victim.getName()).addDeath();
        saveLater();

        values.put("payout", s.money(payout));
        values.put("amount", s.money(total));
        values.put("total", s.money(total));
        values.put("tax", s.money(total.subtract(payout)));

        send(killer, "claimed", values);
        playSound(killer, "claim");
        if (s.broadcastClaim()) {
            broadcast("broadcast-claim", values, null, null);
        }
    }

    // ---------------------------------------------------------------- removing and expiring

    public void remove(CommandSender sender, OfflinePlayer target, boolean refund) {
        Settings s = settings();
        String name = target.getName() == null ? "?" : target.getName();
        Bounty removed = manager.remove(target.getUniqueId());
        if (removed == null) {
            send(sender, "remove-none", Map.of("target", name));
            return;
        }
        if (refund) {
            refund(removed);
        }
        saveLater();
        send(sender, refund ? "removed-refund" : "removed", Map.of(
                "target", name,
                "amount", s.money(removed.total())));
    }

    public void expireOld() {
        Settings s = settings();
        if (s.expireHours() <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean changed = false;
        for (Bounty bounty : manager.expired(now, TimeUnit.HOURS.toMillis(s.expireHours()))) {
            Bounty removed = manager.remove(bounty.target());
            if (removed == null) {
                continue;
            }
            changed = true;
            if (s.refundOnExpire()) {
                refund(removed);
            }
            if (s.broadcastExpire()) {
                broadcast("broadcast-expire", Map.of(
                        "target", removed.targetName(),
                        "amount", s.money(removed.total())), null, null);
            }
        }
        if (changed) {
            saveLater();
        }
    }

    private void refund(Bounty bounty) {
        Settings s = settings();
        for (Bounty.Contribution c : bounty.contributions()) {
            OfflinePlayer payer = Bukkit.getOfflinePlayer(c.id());
            if (!VaultHook.deposit(payer, c.amount())) {
                plugin.getLogger().warning("Could not refund " + c.amount().toPlainString() + " to " + c.name()
                        + " (" + c.id() + ") for the bounty on " + bounty.targetName() + ".");
                continue;
            }
            Player online = payer.getPlayer();
            if (online != null) {
                send(online, "refunded", Map.of(
                        "amount", s.money(c.amount()),
                        "target", bounty.targetName()));
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    public void saveLater() {
        if (!plugin.isEnabled()) {
            store.save(manager);
            return;
        }
        SchedulerUtils.runAsync(plugin, () -> store.save(manager));
    }

    public void saveNow() {
        store.save(manager);
    }

    private static boolean sameAddress(Player a, Player b) {
        InetAddress first = address(a);
        InetAddress second = address(b);
        if (first == null || second == null) {
            return false;
        }
        if (first.isLoopbackAddress() && second.isLoopbackAddress()) {
            return false; // local test servers and proxies without forwarding
        }
        return first.equals(second);
    }

    private static InetAddress address(Player player) {
        InetSocketAddress socket = player == null ? null : player.getAddress();
        return socket == null ? null : socket.getAddress();
    }

    private void send(CommandSender to, String key, Map<String, String> values) {
        MessageService.send(to, settings().prefixed(key), values);
    }

    private void playSound(Player player, String key) {
        SoundSpec spec = settings().sound(key);
        if (spec == null || player == null) {
            return;
        }
        SchedulerUtils.runForPlayer(plugin, player, () -> spec.play(player));
    }

    /**
     * Sends to everyone online and the console, skipping players who already got a personal message.
     */
    private void broadcast(String key, Map<String, String> values, Player skipA, Player skipB) {
        String text = settings().prefixed(key);
        if (text.isBlank()) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.equals(skipA) || player.equals(skipB)) {
                continue;
            }
            MessageService.send(player, text, values);
        }
        MessageService.send(Bukkit.getConsoleSender(), text, values);
    }
}
