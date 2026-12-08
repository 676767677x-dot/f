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
import java.util.*;

public class ShopCommand implements CommandExecutor {
    private final BlixCornSMP plugin;
    public ShopCommand(BlixCornSMP plugin) { this.plugin = plugin; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message(plugin.getConfigString("language.players-only"))); return true; }
        int size = plugin.getConfig().getInt("shop.size", 54);
        Inventory gui = Bukkit.createInventory(player, size, plugin.message(plugin.getConfigString("shop.title")));
        Material frame;
        try { frame = Material.valueOf(plugin.getConfig().getString("shop.frame-material", "BLACK_STAINED_GLASS_PANE").toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException ex) { frame = Material.BLACK_STAINED_GLASS_PANE; }
        ItemStack pane = new ItemStack(frame); ItemMeta paneMeta = pane.getItemMeta(); paneMeta.setDisplayName(" "); pane.setItemMeta(paneMeta);
        for (int i = 0; i < size; i++) gui.setItem(i, pane);
        List<Map<?, ?>> items = plugin.getConfig().getMapList("shop.items");
        int[] slots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};
        int index = 0;
        for (Map<?, ?> row : items) {
            if (index >= slots.length || slots[index] >= size - 9) break;
            try {
                Material material = Material.valueOf(String.valueOf(row.get("material")).toUpperCase(Locale.ROOT));
                int amount = Math.max(1, Math.min(64, Integer.parseInt(String.valueOf(row.containsKey("amount") ? row.get("amount") : 1))));
                double buy = Double.parseDouble(String.valueOf(row.containsKey("buy") ? row.get("buy") : 0));
                double sell = Double.parseDouble(String.valueOf(row.containsKey("sell") ? row.get("sell") : 0));
                String name = String.valueOf(row.containsKey("name") ? row.get("name") : material.name());
                ItemStack stack = new ItemStack(material, amount); ItemMeta meta = stack.getItemMeta(); meta.setDisplayName(plugin.message(name));
                String category = String.valueOf(row.containsKey("category") ? row.get("category") : "General");
                meta.setLore(List.of(plugin.message("&8" + category), plugin.message("&aLeft-click: Buy &e" + plugin.formatMoney(buy)), plugin.message("&cRight-click: Sell &e" + plugin.formatMoney(sell))));
                stack.setItemMeta(meta); gui.setItem(slots[index++], stack);
            } catch (IllegalArgumentException ex) { plugin.getLogger().warning("Invalid shop item in config: " + row); }
        }
        player.openInventory(gui); ShopListener.setOpenShop(player, true); return true;
    }
}
