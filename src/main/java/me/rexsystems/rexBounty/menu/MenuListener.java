package me.rexsystems.rexBounty.menu;

import me.rexsystems.rexBounty.RexBounty;
import me.rexsystems.rexBounty.command.BountyCommand;
import me.rexsystems.rexBounty.util.SchedulerUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

import java.util.UUID;

public final class MenuListener implements Listener {

    private final RexBounty plugin;

    public MenuListener(RexBounty plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof BountyMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getRawSlot();
        // Opening or closing a window inside a click event is unsafe, so it waits for the player's next tick.
        if (slot == menu.spec().previous().slot() && menu.page() > 0) {
            later(player, () -> BountyMenu.open(plugin, player, menu.page() - 1));
            return;
        }
        if (slot == menu.spec().next().slot() && menu.page() < menu.pages() - 1) {
            later(player, () -> BountyMenu.open(plugin, player, menu.page() + 1));
            return;
        }
        if (slot == menu.spec().close().slot()) {
            later(player, player::closeInventory);
            return;
        }
        UUID target = menu.targetAt(slot);
        if (target != null) {
            later(player, () -> {
                player.closeInventory();
                BountyCommand.showBounty(plugin, player, target);
            });
        }
    }

    private void later(Player player, Runnable task) {
        SchedulerUtils.runForPlayerLater(plugin, player, task, 1L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof BountyMenu) {
            event.setCancelled(true);
        }
    }
}
