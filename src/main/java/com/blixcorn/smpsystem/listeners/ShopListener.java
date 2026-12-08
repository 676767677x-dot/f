package com.blixcorn.smpsystem.listeners;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ShopListener implements Listener {
    private final BlixCornSMP plugin;
    private static final Map<UUID, Boolean> openShops = new ConcurrentHashMap<>();
    public ShopListener(BlixCornSMP plugin) { this.plugin = plugin; }
    public static void setOpenShop(Player player, boolean open) { if (open) openShops.put(player.getUniqueId(), true); else openShops.remove(player.getUniqueId()); }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !openShops.containsKey(player.getUniqueId())) return;
        if (!event.getView().getTitle().equals(plugin.message(plugin.getConfigString("shop.title")))) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;
        ItemStack clicked = event.getCurrentItem(); if (clicked == null || clicked.getType() == Material.AIR) return;
        for (Map<?, ?> row : plugin.getConfig().getMapList("shop.items")) {
            if (!clicked.getType().name().equalsIgnoreCase(String.valueOf(row.get("material")))) continue;
            double buy, sell; int amount;
            try {
                buy = Double.parseDouble(String.valueOf(row.containsKey("buy") ? row.get("buy") : 0));
                sell = Double.parseDouble(String.valueOf(row.containsKey("sell") ? row.get("sell") : 0));
                amount = Math.max(1, Math.min(64, Integer.parseInt(String.valueOf(row.containsKey("amount") ? row.get("amount") : clicked.getAmount()))));
            } catch (NumberFormatException ex) { return; }
            if (event.isLeftClick() && plugin.getConfig().getBoolean("shop.buy-left-click", true)) {
                if (plugin.getBalance(player) < buy) { player.sendMessage(plugin.message(plugin.getConfigString("shop.no-funds-message"))); return; }
                plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) - buy);
                player.getInventory().addItem(new ItemStack(clicked.getType(), amount)).values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
                player.sendMessage(plugin.message(plugin.getConfigString("shop.bought-message").replace("{amount}", String.valueOf(amount)).replace("{item}", clicked.getType().name().toLowerCase(Locale.ROOT).replace('_',' ')).replace("{price}", plugin.formatMoney(buy))));
            } else if (event.isRightClick() && plugin.getConfig().getBoolean("shop.sell-right-click", true)) {
                ItemStack requested = new ItemStack(clicked.getType(), amount);
                if (!player.getInventory().containsAtLeast(requested, amount)) { player.sendMessage(plugin.message(plugin.getConfigString("shop.no-items-message"))); return; }
                player.getInventory().removeItem(requested); plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) + sell);
                player.sendMessage(plugin.message(plugin.getConfigString("shop.sold-message").replace("{amount}", String.valueOf(amount)).replace("{item}", clicked.getType().name().toLowerCase(Locale.ROOT).replace('_',' ')).replace("{price}", plugin.formatMoney(sell))));
            }
            plugin.saveData(); return;
        }
    }
    @EventHandler public void onClose(InventoryCloseEvent event) { if (event.getPlayer() instanceof Player player) setOpenShop(player, false); }
}
