package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class HomeCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;

    public HomeCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message(plugin.getConfigString("language.players-only"))); return true; }
        Map<String, Location> homes = plugin.getHomes(player.getUniqueId());
        String name = args.length == 0 ? plugin.getConfig().getString("homes.default-name", "home") : args[0].toLowerCase(Locale.ROOT);
        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "sethome" -> {
                if (!name.matches("[a-zA-Z0-9_-]{1,24}")) { player.sendMessage(plugin.message(plugin.getConfigString("homes.invalid-name-message"))); return true; }
                int limit = plugin.getConfig().getInt("homes.max-homes", 10);
                if (homes.size() >= limit && !homes.containsKey(name)) { player.sendMessage(plugin.message(plugin.getConfigString("homes.limit-message"))); return true; }
                homes.put(name, player.getLocation()); plugin.saveData();
                player.sendMessage(plugin.message(plugin.getConfigString("homes.save-message").replace("{name}", name)));
            }
            case "home" -> {
                Location location = homes.get(name);
                if (location == null || location.getWorld() == null) player.sendMessage(plugin.message(plugin.getConfigString("homes.unknown-home-message").replace("{name}", name)));
                else { player.teleport(location); player.sendMessage(plugin.message(plugin.getConfigString("homes.teleport-message").replace("{name}", name))); }
            }
            case "delhome" -> {
                if (homes.remove(name) == null) player.sendMessage(plugin.message(plugin.getConfigString("homes.unknown-home-message").replace("{name}", name)));
                else { plugin.saveData(); player.sendMessage(plugin.message(plugin.getConfigString("homes.delete-message").replace("{name}", name))); }
            }
            case "homes" -> {
                if (homes.isEmpty()) player.sendMessage(plugin.message("&cYou have no saved homes."));
                else player.sendMessage(plugin.message("&eHomes: &a" + String.join("&7, &a", homes.keySet())));
            }
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !(sender instanceof Player player)) return List.of();
        String start = args[0].toLowerCase(Locale.ROOT); List<String> result = new ArrayList<>();
        for (String home : plugin.getHomes(player.getUniqueId()).keySet()) if (home.startsWith(start)) result.add(home);
        return result;
    }
}
