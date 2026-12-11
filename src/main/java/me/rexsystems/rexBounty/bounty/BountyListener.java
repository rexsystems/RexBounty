package me.rexsystems.rexBounty.bounty;

import me.rexsystems.rexBounty.RexBounty;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;

public final class BountyListener implements Listener {

    private final RexBounty plugin;

    public BountyListener(RexBounty plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null) {
            return;
        }
        plugin.service().claim(victim, killer);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bounty bounty = plugin.bounties().get(player.getUniqueId());
        if (bounty != null) {
            bounty.targetName(player.getName());
        }
        PlayerStats stats = plugin.bounties().statsIfPresent(player.getUniqueId());
        if (stats != null) {
            stats.name(player.getName());
        }
    }
}
