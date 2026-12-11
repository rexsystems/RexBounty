package me.rexsystems.rexBounty.command;

import me.rexsystems.rexBounty.RexBounty;
import me.rexsystems.rexBounty.bounty.Bounty;
import me.rexsystems.rexBounty.bounty.PlayerStats;
import me.rexsystems.rexBounty.config.Settings;
import me.rexsystems.rexBounty.menu.BountyMenu;
import me.rexsystems.rexBounty.util.MessageService;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class BountyCommand implements CommandExecutor, TabCompleter {

    private static final Set<String> ANON_FLAGS = Set.of("-anon", "-a", "anon", "--anonymous", "-anonymous");
    private static final List<String> AMOUNT_HINTS = List.of("1000", "5k", "10k", "100k", "1m");

    private final RexBounty plugin;

    public BountyCommand(RexBounty plugin) {
        this.plugin = plugin;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player player) {
                return list(player);
            }
            return help(sender);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "set", "place", "add" -> set(sender, args);
            case "check", "view", "see" -> check(sender, args);
            case "list", "menu", "gui" -> sender instanceof Player player ? list(player) : top(sender);
            case "top" -> top(sender);
            case "stats" -> stats(sender, args);
            case "remove", "delete", "clear" -> remove(sender, args);
            case "reload" -> reload(sender);
            default -> help(sender);
        };
    }

    private boolean help(CommandSender sender) {
        Settings s = settings();
        send(sender, "help-header", Map.of());
        for (String line : s.help()) {
            MessageService.send(sender, line);
        }
        if (sender.hasPermission("rexbounty.admin")) {
            for (String line : s.adminHelp()) {
                MessageService.send(sender, line);
            }
        }
        return true;
    }

    private boolean set(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexbounty.place")) {
            send(player, "no-permission", Map.of());
            return true;
        }
        if (args.length < 3) {
            send(player, "usage-set", Map.of());
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            send(player, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        boolean anonymous = false;
        for (int i = 3; i < args.length; i++) {
            if (ANON_FLAGS.contains(args[i].toLowerCase(Locale.ROOT))) {
                anonymous = true;
            }
        }
        plugin.service().place(player, target, args[2], anonymous);
        return true;
    }

    private boolean check(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexbounty.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length < 2) {
            if (sender instanceof Player player) {
                showBounty(plugin, sender, player.getUniqueId());
                return true;
            }
            send(sender, "usage-check", Map.of());
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            send(sender, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        if (plugin.bounties().get(target.getUniqueId()) == null) {
            send(sender, "check-none", Map.of("target", nameOf(target)));
            return true;
        }
        showBounty(plugin, sender, target.getUniqueId());
        return true;
    }

    /**
     * Prints one bounty with every contributor, highest first.
     */
    public static void showBounty(RexBounty plugin, CommandSender sender, UUID target) {
        Settings s = plugin.getConfigManager().settings();
        Bounty bounty = plugin.bounties().get(target);
        if (bounty == null) {
            OfflinePlayer player = Bukkit.getOfflinePlayer(target);
            MessageService.send(sender, s.prefixed("check-none"),
                    Map.of("target", player.getName() == null ? "?" : player.getName()));
            return;
        }
        MessageService.send(sender, s.prefixed("check-header"), Map.of(
                "target", bounty.targetName(),
                "total", s.money(bounty.total()),
                "rank", String.valueOf(plugin.bounties().rank(target))));
        List<Bounty.Contribution> contributions = bounty.contributions();
        contributions.sort(Comparator.comparing(Bounty.Contribution::amount).reversed());
        for (Bounty.Contribution c : contributions) {
            MessageService.send(sender, s.message("check-line"), Map.of(
                    "name", c.displayName(s.anonymousName()),
                    "amount", s.money(c.amount())));
        }
    }

    private boolean list(Player player) {
        if (!player.hasPermission("rexbounty.use")) {
            send(player, "no-permission", Map.of());
            return true;
        }
        BountyMenu.open(plugin, player, 0);
        return true;
    }

    private boolean top(CommandSender sender) {
        if (!sender.hasPermission("rexbounty.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        Settings s = settings();
        List<Bounty> top = plugin.bounties().top(s.topSize());
        if (top.isEmpty()) {
            send(sender, "top-empty", Map.of());
            return true;
        }
        send(sender, "top-header", Map.of());
        int rank = 1;
        for (Bounty bounty : top) {
            MessageService.send(sender, s.message("top-line"), Map.of(
                    "rank", String.valueOf(rank++),
                    "target", bounty.targetName(),
                    "amount", s.money(bounty.total())));
        }
        return true;
    }

    private boolean stats(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexbounty.use")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        OfflinePlayer target;
        if (args.length >= 2) {
            target = resolve(args[1]);
            if (target == null) {
                send(sender, "unknown-player", Map.of("player", args[1]));
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            send(sender, "players-only", Map.of());
            return true;
        }
        Settings s = settings();
        PlayerStats stats = plugin.bounties().statsIfPresent(target.getUniqueId());
        Map<String, String> values = new LinkedHashMap<>();
        values.put("player", nameOf(target));
        values.put("claimed", String.valueOf(stats == null ? 0 : stats.claimed()));
        values.put("earned", s.money(stats == null ? BigDecimal.ZERO : stats.earned()));
        values.put("placed", s.money(stats == null ? BigDecimal.ZERO : stats.placed()));
        values.put("deaths", String.valueOf(stats == null ? 0 : stats.deaths()));
        values.put("current", s.money(plugin.bounties().total(target.getUniqueId())));
        send(sender, "stats", values);
        return true;
    }

    private boolean remove(CommandSender sender, String[] args) {
        if (!sender.hasPermission("rexbounty.admin")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length < 2) {
            send(sender, "usage-remove", Map.of());
            return true;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            send(sender, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        boolean refund = settings().refundOnRemove();
        if (args.length >= 3) {
            String flag = args[2].toLowerCase(Locale.ROOT);
            if (flag.equals("norefund") || flag.equals("-norefund")) {
                refund = false;
            } else if (flag.equals("refund") || flag.equals("-refund")) {
                refund = true;
            }
        }
        plugin.service().remove(sender, target, refund);
        return true;
    }

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission("rexbounty.admin")) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        plugin.reloadPlugin();
        send(sender, "reload", Map.of());
        return true;
    }

    /**
     * Finds a player by name without a web lookup. Returns null for names that never joined.
     */
    private OfflinePlayer resolve(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        for (Bounty bounty : plugin.bounties().sorted()) {
            if (bounty.targetName().equalsIgnoreCase(name)) {
                return Bukkit.getOfflinePlayer(bounty.target());
            }
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        if (cached == null || (!cached.hasPlayedBefore() && !cached.isOnline())) {
            return null;
        }
        return cached;
    }

    private String nameOf(OfflinePlayer player) {
        Bounty bounty = plugin.bounties().get(player.getUniqueId());
        if (bounty != null) {
            return bounty.targetName();
        }
        return player.getName() == null ? "?" : player.getName();
    }

    private void send(CommandSender sender, String key, Map<String, String> values) {
        MessageService.send(sender, settings().prefixed(key), values);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> options = new ArrayList<>(List.of("help", "set", "check", "list", "top", "stats"));
            if (sender.hasPermission("rexbounty.admin")) {
                options.add("remove");
                options.add("reload");
            }
            return filter(options, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2) {
            if (sub.equals("remove") || sub.equals("check")) {
                List<String> names = new ArrayList<>();
                for (Bounty bounty : plugin.bounties().sorted()) {
                    names.add(bounty.targetName());
                }
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!names.contains(player.getName())) {
                        names.add(player.getName());
                    }
                }
                return filter(names, args[1]);
            }
            if (sub.equals("set") || sub.equals("place") || sub.equals("add") || sub.equals("stats")) {
                List<String> names = new ArrayList<>();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.equals(sender)) {
                        names.add(player.getName());
                    }
                }
                return filter(names, args[1]);
            }
        }
        if (args.length == 3 && (sub.equals("set") || sub.equals("place") || sub.equals("add"))) {
            return filter(AMOUNT_HINTS, args[2]);
        }
        if (args.length == 4 && (sub.equals("set") || sub.equals("place") || sub.equals("add"))
                && settings().allowAnonymous() && sender.hasPermission("rexbounty.anonymous")) {
            return filter(List.of("-anon"), args[3]);
        }
        if (args.length == 3 && sub.equals("remove")) {
            return filter(List.of("refund", "norefund"), args[2]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String needle = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(needle)) {
                matches.add(option);
            }
        }
        return matches;
    }
}
