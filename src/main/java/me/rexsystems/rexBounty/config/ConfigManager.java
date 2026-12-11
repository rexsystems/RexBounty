package me.rexsystems.rexBounty.config;

import me.rexsystems.rexBounty.RexBounty;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigManager {

    private final RexBounty plugin;
    private volatile Settings settings;

    public ConfigManager(RexBounty plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messageSection = config.getConfigurationSection("messages");
        if (messageSection != null) {
            for (String key : messageSection.getKeys(false)) {
                if (messageSection.isString(key)) {
                    messages.put(key, messageSection.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", "<dark_gray>[<gold>Bounty</gold>]</dark_gray> ");

        BigDecimal min = positive(config, "placing.min-amount", "1");
        if (min.signum() <= 0) {
            min = new BigDecimal("0.01");
        }

        return new Settings(
                config.getBoolean("settings.enabled", true),
                !"full".equalsIgnoreCase(config.getString("settings.number-format", "short")),
                config.getString("settings.currency-format", "${amount}"),
                config.getString("settings.anonymous-name", "Anonymous"),
                Math.max(1, Math.min(100, config.getInt("settings.top-size", 10))),
                min,
                positive(config, "placing.max-amount", "0"),
                positive(config, "placing.max-total", "0"),
                percent(config, "placing.tax-percent"),
                Math.max(0, config.getInt("placing.cooldown-seconds", 30)),
                config.getBoolean("placing.allow-offline-targets", true),
                config.getBoolean("placing.allow-anonymous", true),
                percent(config, "claiming.tax-percent"),
                List.copyOf(config.getStringList("claiming.disabled-worlds")),
                config.getBoolean("anti-abuse.same-ip", true),
                config.getBoolean("anti-abuse.block-contributor-claims", true),
                Math.max(0L, config.getLong("expiry.hours", 0L)),
                config.getBoolean("expiry.refund", true),
                config.getBoolean("removal.refund-by-default", true),
                config.getBoolean("broadcast.place", true),
                positive(config, "broadcast.place-min-amount", "0"),
                config.getBoolean("broadcast.claim", true),
                config.getBoolean("broadcast.expire", false),
                config.getBoolean("broadcast.notify-target", true),
                readMenu(config),
                readSounds(config),
                Map.copyOf(messages),
                List.copyOf(config.getStringList("messages.help")),
                List.copyOf(config.getStringList("messages.help-admin"))
        );
    }

    private MenuSpec readMenu(FileConfiguration config) {
        MenuSpec defaults = MenuSpec.defaults();
        int rows = Math.max(2, Math.min(6, config.getInt("menu.rows", defaults.rows())));
        int size = rows * 9;
        List<String> lore = config.getStringList("menu.head-lore");
        MenuSpec.Button previous = button(config, "previous", defaults.previous(), size);
        MenuSpec.Button next = button(config, "next", defaults.next(), size);
        MenuSpec.Button close = button(config, "close", defaults.close(), size);
        MenuSpec.Button empty = button(config, "empty", defaults.empty(), size);
        int contentEnd = (rows - 1) * 9;
        if (previous.slot() < contentEnd || next.slot() < contentEnd || close.slot() < contentEnd
                || previous.slot() == next.slot() || previous.slot() == close.slot() || next.slot() == close.slot()) {
            plugin.getLogger().warning("Menu buttons must sit in the last row on different slots. Using the last row defaults.");
            previous = new MenuSpec.Button(contentEnd, previous.material(), previous.name());
            close = new MenuSpec.Button(contentEnd + 4, close.material(), close.name());
            next = new MenuSpec.Button(contentEnd + 8, next.material(), next.name());
        }
        return new MenuSpec(
                text(config, "menu.title", defaults.title()),
                rows,
                text(config, "menu.filler", defaults.filler()),
                text(config, "menu.head-name", defaults.headName()),
                lore.isEmpty() ? defaults.headLore() : List.copyOf(lore),
                previous,
                next,
                close,
                empty
        );
    }

    private static MenuSpec.Button button(FileConfiguration config, String key, MenuSpec.Button fallback, int size) {
        int slot = config.getInt("menu." + key + "-slot", fallback.slot());
        if (slot < 0 || slot >= size) {
            slot = Math.min(fallback.slot(), size - 1);
        }
        return new MenuSpec.Button(
                slot,
                text(config, "menu." + key + "-material", fallback.material()),
                text(config, "menu." + key + "-name", fallback.name())
        );
    }

    private Map<String, SoundSpec> readSounds(FileConfiguration config) {
        Map<String, SoundSpec> sounds = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return sounds;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            sounds.put(key.toLowerCase(Locale.ROOT), new SoundSpec(
                    child.getBoolean("enabled", false),
                    child.getString("sound", "ui.button.click"),
                    (float) child.getDouble("volume", 1.0),
                    (float) child.getDouble("pitch", 1.0)
            ));
        }
        return Map.copyOf(sounds);
    }

    private static String text(FileConfiguration config, String path, String fallback) {
        String value = config.getString(path);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static BigDecimal positive(FileConfiguration config, String path, String fallback) {
        BigDecimal value = decimal(config.get(path), fallback);
        return value.signum() < 0 ? BigDecimal.ZERO : value;
    }

    private static BigDecimal percent(FileConfiguration config, String path) {
        BigDecimal value = positive(config, path, "0");
        return value.min(new BigDecimal("100"));
    }

    private static BigDecimal decimal(Object raw, String fallback) {
        if (raw == null) {
            return new BigDecimal(fallback);
        }
        try {
            return new BigDecimal(raw.toString().trim());
        } catch (NumberFormatException ex) {
            return new BigDecimal(fallback);
        }
    }
}
