package me.rexsystems.rexBounty.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexBounty.RexBounty;
import me.rexsystems.rexBounty.bounty.Bounty;
import me.rexsystems.rexBounty.bounty.BountyManager;
import me.rexsystems.rexBounty.bounty.PlayerStats;
import me.rexsystems.rexBounty.config.Settings;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * %rexbounty_amount%, %rexbounty_top_1_name%, and the rest. See docs/reference/placeholders.md.
 */
public final class RexBountyPlaceholders extends PlaceholderExpansion {

    private final RexBounty plugin;

    public RexBountyPlaceholders(RexBounty plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexbounty";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        Settings s = plugin.getConfigManager().settings();
        BountyManager bounties = plugin.bounties();
        String key = params.toLowerCase(Locale.ROOT);

        if (key.startsWith("top_")) {
            return top(key, s, bounties);
        }
        switch (key) {
            case "total" -> {
                return s.money(bounties.grandTotal());
            }
            case "total_raw" -> {
                return bounties.grandTotal().toPlainString();
            }
            case "count" -> {
                return String.valueOf(bounties.count());
            }
            default -> {
            }
        }

        if (player == null) {
            return "";
        }
        BigDecimal current = bounties.total(player.getUniqueId());
        PlayerStats stats = bounties.statsIfPresent(player.getUniqueId());
        return switch (key) {
            case "amount" -> s.money(current);
            case "amount_raw" -> current.toPlainString();
            case "has" -> String.valueOf(current.signum() > 0);
            case "rank" -> {
                int rank = bounties.rank(player.getUniqueId());
                yield rank == 0 ? "" : String.valueOf(rank);
            }
            case "contributors" -> {
                Bounty bounty = bounties.get(player.getUniqueId());
                yield String.valueOf(bounty == null ? 0 : bounty.contributorCount());
            }
            case "claimed" -> String.valueOf(stats == null ? 0 : stats.claimed());
            case "earned" -> s.money(stats == null ? BigDecimal.ZERO : stats.earned());
            case "earned_raw" -> stats == null ? "0" : stats.earned().toPlainString();
            case "placed" -> s.money(stats == null ? BigDecimal.ZERO : stats.placed());
            case "placed_raw" -> stats == null ? "0" : stats.placed().toPlainString();
            case "deaths" -> String.valueOf(stats == null ? 0 : stats.deaths());
            default -> null;
        };
    }

    /**
     * top_&lt;n&gt;_name, top_&lt;n&gt;_amount, top_&lt;n&gt;_amount_raw
     */
    private static String top(String key, Settings s, BountyManager bounties) {
        String[] parts = key.split("_", 3);
        if (parts.length < 3) {
            return null;
        }
        int position;
        try {
            position = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            return null;
        }
        List<Bounty> sorted = bounties.sorted();
        Bounty bounty = position >= 1 && position <= sorted.size() ? sorted.get(position - 1) : null;
        return switch (parts[2]) {
            case "name" -> bounty == null ? "-" : bounty.targetName();
            case "amount" -> bounty == null ? "-" : s.money(bounty.total());
            case "amount_raw" -> bounty == null ? "0" : bounty.total().toPlainString();
            default -> null;
        };
    }
}
