package com.blixcorn.smpsystem.integrations;

import com.blixcorn.smpsystem.BlixCornSMP;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public final class BlixPlaceholders extends PlaceholderExpansion {
    private final BlixCornSMP plugin;
    public BlixPlaceholders(BlixCornSMP plugin) { this.plugin = plugin; }
    @Override public @NotNull String getIdentifier() { return "blixcorn"; }
    @Override public @NotNull String getAuthor() { return "676767677x-dot"; }
    @Override public @NotNull String getVersion() { return plugin.getDescription().getVersion(); }
    @Override public boolean persist() { return true; }
    @Override public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        return switch (params.toLowerCase()) {
            case "balance", "money" -> plugin.formatMoney(plugin.getBalance(player.getUniqueId()));
            case "shards" -> String.valueOf(plugin.getSystemData().getLong("shards." + player.getUniqueId()));
            case "homes" -> String.valueOf(plugin.getHomes(player.getUniqueId()).size());
            case "name" -> player.getName() == null ? "" : player.getName();
            default -> null;
        };
    }
}
