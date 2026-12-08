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
        if (open) openShops.put(player.getUniqueId(), true);
        else openShops.remove(player.getUniqueId());
    }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !openShops.containsKey(player.getUniqueId())) return;
        if (!event.getView().getTitle().equals(plugin.message(plugin.getConfigString("shop.title")))) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        double buy = -1, sell = -1;
        int amount = 1;
        for (Map<?, ?> item : plugin.getConfig().getMapList("shop.items")) {
            if (clicked.getType().name().equalsIgnoreCase(String.valueOf(item.get("material")))) {
                try {
                    buy = Double.parseDouble(String.valueOf(item.getOrDefault("buy", 0)));
                    sell = Double.parseDouble(String.valueOf(item.getOrDefault("sell", 0)));
                    amount = Integer.parseInt(String.valueOf(item.getOrDefault("amount", 1)));
                } catch (NumberFormatException ex) { return; }
                break;
            }
        }
        if (buy < 0 || sell < 0) return;

        if (event.isLeftClick() && plugin.getConfig().getBoolean("shop.buy-left-click", true)) {
            if (plugin.getBalance(player) < buy) {
                player.sendMessage(plugin.message(plugin.getConfigString("shop.no-funds-message")));
                return;
            }
            plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) - buy);
            ItemStack purchase = new ItemStack(clicked.getType(), amount);
            for (ItemStack overflow : player.getInventory().addItem(purchase).values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), overflow);
            }
            player.sendMessage(plugin.message(plugin.getConfigString("shop.bought-message")
                    .replace("{amount}", String.valueOf(amount)).replace("{item}", clicked.getType().name().toLower().replace('_', ' '))
                    .replace("{price}", plugin.formatMoney(buy))));
        } else if (event.isRightClick() && plugin.getConfig().getBoolean("shop.sell-right-click", true)) {
            ItemStack requested = new ItemStack(clicked.getType(), amount);
            if (!player.getInventory().containsAtLeast(requested, amount)) {
                player.sendMessage(plugin.message(plugin.getConfigString("shop.no-items-message")));
                return;
            }
            player.getInventory().removeItem(requested);
            plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) + sell);
            player.sendMessage(plugin.message(plugin.getConfigString("shop.sold-message")
                    .replace("{amount}", String.valueOf(amount)).replace("{item}", clicked.getType().name().toLower().replace('_', ' '))
                    .replace("{price}", plugin.formatMoney(sell))));
        }
        plugin.saveData();
    }

    @EventHandler public void onClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player) setOpenShop(player, false);
    }
}
