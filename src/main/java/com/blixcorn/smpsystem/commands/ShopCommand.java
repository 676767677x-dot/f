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
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message(plugin.getConfigString("language.players-only")));
            return true;
        }

        int size = plugin.getConfig().getInt("shop.size", 54);
        Inventory gui = Bukkit.createInventory(player, size, plugin.message(plugin.getConfigString("shop.title")));

        String frameName = plugin.getConfig().getString("shop.frame-material", "BLACK_STAINED_GLASS_PANE");
        Material frame;
        try { frame = Material.valueOf(frameName.toUpperCase()); } catch (IllegalArgumentException ex) { frame = Material.BLACK_STAINED_GLASS_PANE; }
        ItemStack border = new ItemStack(frame);
        ItemMeta borderMeta = border.getItemMeta();
        borderMeta.setDisplayName(plugin.message(" ")); border.setItemMeta(borderMeta);
        for (int i = 0; i < size; i++) gui.setItem(i, border);

        int slot = 10;
        for (Map<?, ?> item : plugin.getConfig().getMapList("shop.items")) {
            while (slot < size && (slot % 9 == 0 || slot % 9 == 8)) slot++;
            if (slot >= size - 9) break;
            try {
                Material material = Material.valueOf(String.valueOf(item.get("material")).toUpperCase());
                String itemName = String.valueOf(item.getOrDefault("name", material.name()));
                double buy = Double.parseDouble(String.valueOf(item.getOrDefault("buy", 0)));
                double sell = Double.parseDouble(String.valueOf(item.getOrDefault("sell", 0)));
                int amount = Integer.parseInt(String.valueOf(item.getOrDefault("amount", 1)));

                ItemStack stack = new ItemStack(material, amount);
                ItemMeta meta = stack.getItemMeta();
                meta.setDisplayName(plugin.message(itemName));
                List<String> lore = new ArrayList<>();
                lore.add(plugin.message("&7Category: &f" + item.getOrDefault("category", "general")));
                lore.add(plugin.message("&aLeft-click: Buy &e" + plugin.formatMoney(buy) + " &7(" + amount + "x)"));
                lore.add(plugin.message("&cRight-click: Sell &e" + plugin.formatMoney(sell) + " &7(" + amount + "x)"));
                lore.add(plugin.message("&8" + material.name()));
                meta.setLore(lore);
                stack.setItemMeta(meta);
                gui.setItem(slot++, stack);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Invalid shop item in config: " + item);
            }
        }

        player.openInventory(gui);
        ShopListener.setOpenShop(player, true);
        return true;
    }
}
