package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import com.blixcorn.smpsystem.gui.GuiManager;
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

public final class HomeCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;
    private final GuiManager gui;

    public HomeCommand(BlixCornSMP plugin) { this(plugin, null); }
    public HomeCommand(BlixCornSMP plugin, GuiManager gui) { this.plugin = plugin; this.gui = gui; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message("&cPlayers only.")); return true; }
        Map<String, Location> homes = plugin.getHomes(player.getUniqueId());
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        if ((cmd.equals("home") || cmd.equals("homes")) && args.length == 0 && gui != null) { gui.openHomes(player); return true; }
        String name = args.length == 0 ? plugin.getConfig().getString("homes.default-name", "home") : args[0].toLowerCase(Locale.ROOT);
        switch (cmd) {
            case "sethome" -> {
                if (!name.matches("[A-Za-z0-9_-]{1,24}")) { player.sendMessage(plugin.message("&cHome name must be 1-24 letters, numbers, _ or -.")); return true; }
                int limit = plugin.getConfig().getInt("homes.max-homes", plugin.getConfig().getInt("max-homes", 10));
                if (homes.size() >= limit && !homes.containsKey(name)) { player.sendMessage(plugin.message("&cYou reached the maximum home limit.")); return true; }
                homes.put(name, player.getLocation()); plugin.saveData(); player.sendMessage(plugin.message("&aHome &e" + name + " &asaved."));
            }
            case "home" -> {
                Location location = homes.get(name);
                if (location == null || location.getWorld() == null) player.sendMessage(plugin.message("&cUnknown home: &e" + name));
                else { player.teleport(location); player.sendMessage(plugin.message("&aTeleported to &e" + name + "&a.")); }
            }
            case "delhome" -> {
                if (homes.remove(name) == null) player.sendMessage(plugin.message("&cUnknown home: &e" + name));
                else { plugin.saveData(); player.sendMessage(plugin.message("&aHome &e" + name + " &cdeleted.")); }
            }
            case "homes" -> {
                if (homes.isEmpty()) player.sendMessage(plugin.message("&7You have no saved homes."));
                else player.sendMessage(plugin.message("&6Homes: &e" + String.join("&7, &e", homes.keySet())));
            }
            default -> player.sendMessage(plugin.message("&cUnknown command."));
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !(sender instanceof Player player)) return List.of();
        String start = args[0].toLowerCase(Locale.ROOT); List<String> result = new ArrayList<>();
        for (String home : plugin.getHomes(player.getUniqueId()).keySet()) if (home.toLowerCase(Locale.ROOT).startsWith(start)) result.add(home);
        return result;
    }
}
