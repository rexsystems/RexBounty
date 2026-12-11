package me.rexsystems.rexBounty.bounty;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Reads and writes {@code data.yml}. Writes go to a temp file first, then replace the old file.
 */
public final class BountyStore {

    private final File file;
    private final Logger logger;
    private final Object writeLock = new Object();

    public BountyStore(File file, Logger logger) {
        this.file = file;
        this.logger = logger;
    }

    public void load(BountyManager manager) {
        List<Bounty> bounties = new ArrayList<>();
        List<PlayerStats> stats = new ArrayList<>();
        if (!file.exists()) {
            manager.load(bounties, stats);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);

        ConfigurationSection bountySection = yaml.getConfigurationSection("bounties");
        if (bountySection != null) {
            for (String key : bountySection.getKeys(false)) {
                UUID target = uuid(key);
                ConfigurationSection entry = bountySection.getConfigurationSection(key);
                if (target == null || entry == null) {
                    continue;
                }
                long created = entry.getLong("created", System.currentTimeMillis());
                long updated = entry.getLong("updated", created);
                Bounty bounty = new Bounty(target, entry.getString("name", "?"), created);
                ConfigurationSection contributions = entry.getConfigurationSection("contributions");
                if (contributions != null) {
                    for (String contributorKey : contributions.getKeys(false)) {
                        UUID contributor = uuid(contributorKey);
                        ConfigurationSection c = contributions.getConfigurationSection(contributorKey);
                        if (contributor == null || c == null) {
                            continue;
                        }
                        BigDecimal amount = decimal(c.getString("amount"));
                        if (amount.signum() <= 0) {
                            continue;
                        }
                        bounty.restore(new Bounty.Contribution(contributor, c.getString("name", "?"), amount,
                                c.getBoolean("anonymous", false)), updated);
                    }
                }
                bounties.add(bounty);
            }
        }

        ConfigurationSection statSection = yaml.getConfigurationSection("stats");
        if (statSection != null) {
            for (String key : statSection.getKeys(false)) {
                UUID id = uuid(key);
                ConfigurationSection entry = statSection.getConfigurationSection(key);
                if (id == null || entry == null) {
                    continue;
                }
                PlayerStats value = new PlayerStats(id, entry.getString("name", "?"));
                value.restore(entry.getInt("claimed", 0), decimal(entry.getString("earned")),
                        decimal(entry.getString("placed")), entry.getInt("deaths", 0));
                stats.add(value);
            }
        }
        manager.load(bounties, stats);
    }

    /**
     * Takes a snapshot and writes it. Calls are serialized, and each write holds the newest state.
     */
    public void save(BountyManager manager) {
        synchronized (writeLock) {
            YamlConfiguration yaml = new YamlConfiguration();
            for (Bounty bounty : manager.all()) {
                String base = "bounties." + bounty.target();
                yaml.set(base + ".name", bounty.targetName());
                yaml.set(base + ".created", bounty.createdAt());
                yaml.set(base + ".updated", bounty.updatedAt());
                for (Bounty.Contribution c : bounty.contributions()) {
                    String path = base + ".contributions." + c.id();
                    yaml.set(path + ".name", c.name());
                    yaml.set(path + ".amount", c.amount().toPlainString());
                    yaml.set(path + ".anonymous", c.anonymous());
                }
            }
            for (PlayerStats value : manager.allStats()) {
                String base = "stats." + value.id();
                yaml.set(base + ".name", value.name());
                yaml.set(base + ".claimed", value.claimed());
                yaml.set(base + ".earned", value.earned().toPlainString());
                yaml.set(base + ".placed", value.placed().toPlainString());
                yaml.set(base + ".deaths", value.deaths());
            }
            try {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    throw new IOException("Could not create " + parent);
                }
                Path temp = new File(parent, file.getName() + ".tmp").toPath();
                Files.writeString(temp, yaml.saveToString(), StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicFailed) {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                logger.warning("Could not save " + file.getName() + ": " + ex.getMessage());
            }
        }
    }

    private static UUID uuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static BigDecimal decimal(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }
}
