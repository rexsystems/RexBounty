package me.rexsystems.rexBounty;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexBounty.bounty.BountyListener;
import me.rexsystems.rexBounty.bounty.BountyManager;
import me.rexsystems.rexBounty.bounty.BountyService;
import me.rexsystems.rexBounty.bounty.BountyStore;
import me.rexsystems.rexBounty.command.BountyCommand;
import me.rexsystems.rexBounty.config.ConfigManager;
import me.rexsystems.rexBounty.economy.VaultHook;
import me.rexsystems.rexBounty.menu.MenuListener;
import me.rexsystems.rexBounty.papi.RexBountyPlaceholders;
import me.rexsystems.rexBounty.util.SchedulerUtils;
import org.bukkit.command.PluginCommand;
import org.bstats.bukkit.Metrics;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class RexBounty extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36002;

    private static final long EXPIRY_CHECK_TICKS = 20L * 60L;

    private ConfigManager configManager;
    private BountyManager bounties;
    private BountyStore store;
    private BountyService service;
    private ScheduledTask expiryTask;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.bounties = new BountyManager();
        this.store = new BountyStore(new File(getDataFolder(), "data.yml"), getLogger());
        this.store.load(bounties);
        this.service = new BountyService(this, bounties, store);

        getServer().getPluginManager().registerEvents(new BountyListener(this), this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);

        BountyCommand command = new BountyCommand(this);
        PluginCommand pluginCommand = getCommand("rexbounty");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RexBountyPlaceholders(this).register();
        }

        this.expiryTask = SchedulerUtils.runSyncRepeating(this, () -> service.expireOld(),
                EXPIRY_CHECK_TICKS, EXPIRY_CHECK_TICKS);

        // Vault economies often register late, so check once the server has finished starting.
        SchedulerUtils.runSyncLater(this, () -> {
            if (!VaultHook.available()) {
                getLogger().warning("No Vault economy found. Bounties can't be placed or paid until one is installed.");
            }
        }, 20L);

        new Metrics(this, BSTATS_PLUGIN_ID);
        getLogger().info("RexBounty enabled with " + bounties.count() + " open bounties.");
    }

    @Override
    public void onDisable() {
        if (expiryTask != null) {
            expiryTask.cancel();
        }
        if (store != null && bounties != null) {
            store.save(bounties);
        }
        getLogger().info("RexBounty disabled.");
    }

    public void reloadPlugin() {
        configManager.reload();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public BountyManager bounties() {
        return bounties;
    }

    public BountyService service() {
        return service;
    }
}
