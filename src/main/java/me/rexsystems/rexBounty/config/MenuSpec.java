package me.rexsystems.rexBounty.config;

import java.util.List;

public record MenuSpec(
        String title,
        int rows,
        String filler,
        String headName,
        List<String> headLore,
        Button previous,
        Button next,
        Button close,
        Button empty
) {

    public int size() {
        return rows * 9;
    }

    /**
     * Heads fill every row except the last, which holds the buttons.
     */
    public int contentSlots() {
        return (rows - 1) * 9;
    }

    public static MenuSpec defaults() {
        return new MenuSpec(
                "<dark_gray>Bounties <gray>({page}/{pages})",
                6,
                "BLACK_STAINED_GLASS_PANE",
                "<gold>{target}",
                List.of("<gray>Bounty: <green>{amount}", "<gray>Rank: <yellow>#{rank}"),
                new Button(45, "ARROW", "<yellow>Previous page"),
                new Button(53, "ARROW", "<yellow>Next page"),
                new Button(49, "BARRIER", "<red>Close"),
                new Button(22, "PAPER", "<gray>No bounties right now")
        );
    }

    public record Button(int slot, String material, String name) {
    }
}
