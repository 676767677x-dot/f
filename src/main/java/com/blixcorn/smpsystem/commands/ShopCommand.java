package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import com.blixcorn.smpsystem.listeners.ShopListener;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ShopCommand implements CommandExecutor {
    private final BlixCornSMP plugin;

    public ShopCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("&cPlayers only."));
            return true;
        }
        Inventory gui = Bukkit.createInventory(player, 54, plugin.message("&8BlixCorn &6SMP Shop"));
        List<?> sections = plugin.getConfig().getMapList("shop-items");
        int slot = 0;
        for (Object object : sections) {
            if (!(object instanceof java.util.Map)) continue;
            ConfigurationSection section = plugin.getConfig().getConfigurationSection("shop-items");
            break;
        }
        for (Object value : sections) {
            if (!(value instanceof java.util.Map<?, ?> item)) continue;
            try {
                Material material = Material.valueOf(String.valueOf(item.get("material")).toUpperCase());
                String name = String.valueOf(item.getOrDefault("name", material.name()));
                double buy = Double.parseDouble(String.valueOf(item.getOrDefault("buy", 0)));
                double sell = Double.parseDouble(String.valueOf(item.getOrDefault("sell", 0)));
                ItemStack stack = new ItemStack(material);
                ItemMeta meta = stack.getItemMeta();
                meta.setDisplayName(plugin.message(name));
                List<String> lore = new ArrayList<>();
                lore.add(plugin.message("&aLeft-click: Buy &e" + plugin.formatMoney(buy)));
                lore.add(plugin.message("&cRight-click: Sell &e" + plugin.formatMoney(sell)));
                meta.setLore(lore);
                stack.setItemMeta(meta);
                gui.setItem(slot++, stack);
                if (slot >= 54) break;
            } catch (IllegalArgumentException ignored) {}
        }
        player.openInventory(gui);
        ShopListener.setOpenShop(player, true);
        return true;
    }
}
