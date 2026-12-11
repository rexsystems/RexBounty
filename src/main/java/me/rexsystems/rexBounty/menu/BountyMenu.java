package me.rexsystems.rexBounty.menu;

import me.rexsystems.rexBounty.RexBounty;
import me.rexsystems.rexBounty.bounty.Bounty;
import me.rexsystems.rexBounty.config.MenuSpec;
import me.rexsystems.rexBounty.config.Settings;
import me.rexsystems.rexBounty.util.MessageService;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * One page of the bounty list. The holder remembers which head sits in which slot.
 */
public final class BountyMenu implements InventoryHolder {

    private final RexBounty plugin;
    private final Settings settings;
    private final int page;
    private final int pages;
    private final Map<Integer, UUID> heads = new HashMap<>();
    private final Inventory inventory;

    private BountyMenu(RexBounty plugin, int requestedPage) {
        this.plugin = plugin;
        this.settings = plugin.getConfigManager().settings();
        MenuSpec spec = settings.menu();
        List<Bounty> all = plugin.bounties().sorted();
        int perPage = spec.contentSlots();
        this.pages = Math.max(1, (all.size() + perPage - 1) / perPage);
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));

        Map<String, String> titleValues = Map.of(
                "page", String.valueOf(page + 1),
                "pages", String.valueOf(pages));
        this.inventory = Bukkit.createInventory(this, spec.size(), MessageService.parse(spec.title(), titleValues));

        ItemStack filler = item(spec.filler(), " ", List.of(), Map.of());
        for (int slot = spec.contentSlots(); slot < spec.size(); slot++) {
            inventory.setItem(slot, filler);
        }

        int start = page * perPage;
        int end = Math.min(all.size(), start + perPage);
        for (int i = start; i < end; i++) {
            Bounty bounty = all.get(i);
            int slot = i - start;
            inventory.setItem(slot, head(bounty, i + 1));
            heads.put(slot, bounty.target());
        }

        if (all.isEmpty()) {
            MenuSpec.Button empty = spec.empty();
            inventory.setItem(empty.slot(), item(empty.material(), empty.name(), List.of(), Map.of()));
        }
        if (page > 0) {
            inventory.setItem(spec.previous().slot(), button(spec.previous()));
        }
        if (page < pages - 1) {
            inventory.setItem(spec.next().slot(), button(spec.next()));
        }
        inventory.setItem(spec.close().slot(), button(spec.close()));
    }

    public static void open(RexBounty plugin, Player player, int page) {
        BountyMenu menu = new BountyMenu(plugin, page);
        player.openInventory(menu.getInventory());
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public int page() {
        return page;
    }

    public int pages() {
        return pages;
    }

    public MenuSpec spec() {
        return settings.menu();
    }

    public UUID targetAt(int slot) {
        return heads.get(slot);
    }

    private ItemStack head(Bounty bounty, int rank) {
        MenuSpec spec = settings.menu();
        String top = "-";
        java.math.BigDecimal best = java.math.BigDecimal.ZERO;
        for (Bounty.Contribution c : bounty.contributions()) {
            if (c.amount().compareTo(best) > 0) {
                best = c.amount();
                top = c.displayName(settings.anonymousName());
            }
        }
        Map<String, String> values = new HashMap<>();
        values.put("target", bounty.targetName());
        values.put("amount", settings.money(bounty.total()));
        values.put("contributors", String.valueOf(bounty.contributorCount()));
        values.put("top", top);
        values.put("rank", String.valueOf(rank));

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        if (meta != null) {
            meta.setPlayerProfile(Bukkit.createProfile(bounty.target(), safeName(bounty.targetName())));
            decorate(meta, spec.headName(), spec.headLore(), values);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack button(MenuSpec.Button button) {
        return item(button.material(), button.name(), List.of(), Map.of());
    }

    private static ItemStack item(String materialName, String name, List<String> lore, Map<String, String> values) {
        Material material = materialName == null ? null : Material.matchMaterial(materialName);
        if (material == null || !material.isItem() || material.isAir()) {
            material = Material.GRAY_STAINED_GLASS_PANE;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            decorate(meta, name, lore, values);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static void decorate(ItemMeta meta, String name, List<String> lore, Map<String, String> values) {
        meta.displayName(plain(MessageService.parse(name, values)));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(plain(MessageService.parse(line, values)));
        }
        meta.lore(lines);
    }

    private static Component plain(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static String safeName(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_]{1,16}")) {
            return null;
        }
        return name;
    }
}
