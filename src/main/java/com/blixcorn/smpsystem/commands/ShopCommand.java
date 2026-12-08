package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import com.blixcorn.smpsystem.listeners.ShopListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ShopCommand implements CommandExecutor {
    private final BlixCornSMP plugin;
    public ShopCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message("&cPlayers only.")); return true; }
        Inventory gui = Bukkit.createInventory(player, 54, plugin.message("&8BlixCorn &6SMP Shop"));
        int slot = 0;
        for (Map<?, ?> item : plugin.getConfig().getMapList("shop-items")) {
            try {
                Material material = Material.valueOf(String.valueOf(item.get("material")).toUpperCase());
                String itemName = String.valueOf(item.containsKey("name") ? item.get("name") : material.name());
                double buy = Double.parseDouble(String.valueOf(item.containsKey("buy") ? item.get("buy") : 0));
                double sell = Double.parseDouble(String.valueOf(item.containsKey("sell") ? item.get("sell") : 0));
                ItemStack stack = new ItemStack(material);
                ItemMeta meta = stack.getItemMeta();
                meta.setDisplayName(plugin.message(itemName));
                meta.setLore(List.of(plugin.message("&aLeft-click: Buy &e" + plugin.formatMoney(buy)), plugin.message("&cRight-click: Sell &e" + plugin.formatMoney(sell))));
                stack.setItemMeta(meta);
                gui.setItem(slot++, stack);
                if (slot >= 54) break;
            } catch (IllegalArgumentException ignored) { plugin.getLogger().warning("Invalid shop item in config: " + item); }
        }
        player.openInventory(gui); ShopListener.setOpenShop(player, true); return true;
    }
}
