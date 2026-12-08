package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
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

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("&cPlayers only."));
            return true;
        }
        Map<String, Location> homes = plugin.getHomes(player.getUniqueId());
        String name = args.length == 0 ? "home" : args[0].toLowerCase(Locale.ROOT);

        switch (command.getName().toLowerCase(Locale.ROOT)) {
            case "sethome" -> {
                if (homes.size() >= plugin.getConfig().getInt("max-homes", 10) && !homes.containsKey(name)) {
                    player.sendMessage(plugin.message("&cYou reached the maximum home limit."));
                    return true;
                }
                homes.put(name, player.getLocation());
                plugin.saveData();
                player.sendMessage(plugin.message("&aHome '&e" + name + "&a' saved!"));
            }
            case "home" -> {
                Location location = homes.get(name);
                if (location == null) {
                    player.sendMessage(plugin.message("&cUnknown home: &e" + name));
                } else {
                    player.teleport(location);
                    player.sendMessage(plugin.message("&aTeleported to '&e" + name + "&a'."));
                }
            }
            case "delhome" -> {
                if (homes.remove(name) == null) {
                    player.sendMessage(plugin.message("&cUnknown home: &e" + name));
                } else {
                    plugin.saveData();
                    player.sendMessage(plugin.message("&aDeleted home '&e" + name + "&a'."));
                }
            }
            case "homes" -> {
                if (homes.isEmpty()) player.sendMessage(plugin.message("&cYou have no saved homes."));
                else player.sendMessage(plugin.message("&eYour homes: &a" + String.join("&7, &a", homes.keySet())));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1 && sender instanceof Player player) {
            String start = args[0].toLowerCase(Locale.ROOT);
            List<String> result = new ArrayList<>();
            for (String home : plugin.getHomes(player.getUniqueId()).keySet()) {
                if (home.startsWith(start)) result.add(home);
            }
            return result;
        }
        return List.of();
    }
}
