package com.blixcorn.smpsystem.listeners;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ShopListener implements Listener {
    private final BlixCornSMP plugin;
    private static final Map<UUID, Boolean> openShops = new ConcurrentHashMap<>();

    public ShopListener(BlixCornSMP plugin) { this.plugin = plugin; }

    public static void setOpenShop(Player player, boolean open) {
        if (open) openShops.put(player.getUniqueId(), true); else openShops.remove(player.getUniqueId());
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !openShops.containsKey(player.getUniqueId())) return;
        if (!event.getView().getTitle().equals(plugin.message("&8BlixCorn &6SMP Shop"))) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        double buy = 0, sell = 0;
        for (Object value : plugin.getConfig().getMapList("shop-items")) {
            if (!(value instanceof java.util.Map<?, ?> item)) continue;
            String material = String.valueOf(item.get("material")).toUpperCase();
            if (material.equals(clicked.getType().name())) {
                buy = Double.parseDouble(String.valueOf(item.getOrDefault("buy", 0)));
                sell = Double.parseDouble(String.valueOf(item.getOrDefault("sell", 0)));
                break;
            }
        }

        if (event.isLeftClick()) {
            if (plugin.getBalance(player) < buy) {
                player.sendMessage(plugin.message("&cNot enough money."));
                return;
            }
            plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) - buy);
            player.getInventory().addItem(new ItemStack(clicked.getType(), 1));
            player.sendMessage(plugin.message("&aBought &e1 " + clicked.getType().name().toLowerCase() + " &afor &e" + plugin.formatMoney(buy)));
        } else if (event.isRightClick()) {
            if (!player.getInventory().contains(clicked.getType())) {
                player.sendMessage(plugin.message("&cYou do not have this item."));
                return;
            }
            player.getInventory().removeItem(new ItemStack(clicked.getType(), 1));
            plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) + sell);
            player.sendMessage(plugin.message("&aSold &e1 " + clicked.getType().name().toLowerCase() + " &afor &e" + plugin.formatMoney(sell)));
        }
        plugin.saveData();
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) setOpenShop(player, false);
    }
}
