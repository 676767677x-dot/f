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

public class HomeCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;
    private final GuiManager gui;

    public HomeCommand(BlixCornSMP plugin, GuiManager gui) { this.plugin = plugin; this.gui = gui; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message("&cPlayers only.")); return true; }
        Map<String, Location> homes = plugin.getHomes(player.getUniqueId());
        String commandName = command.getName().toLowerCase(Locale.ROOT);
        if ((commandName.equals("home") || commandName.equals("homes")) && args.length == 0) {
            gui.openHomes(player);
            return true;
        }
        String name = args.length == 0 ? "home" : args[0].toLowerCase(Locale.ROOT);
        switch (commandName) {
            case "sethome" -> {
                if (!name.matches("[a-zA-Z0-9_-]{1,24}")) { player.sendMessage(plugin.message("&cاسم البيت يجب أن يكون من 1 إلى 24 حرفاً أو رقماً.")); return true; }
                if (homes.size() >= plugin.getConfig().getInt("max-homes", 10) && !homes.containsKey(name)) { player.sendMessage(plugin.message("&cوصلت للحد الأقصى للبيوت.")); return true; }
                homes.put(name, player.getLocation()); plugin.saveData();
                player.sendMessage(plugin.message("&aتم حفظ البيت &e" + name + "&a."));
            }
            case "home" -> {
                Location location = homes.get(name);
                if (location == null || location.getWorld() == null) player.sendMessage(plugin.message("&cالبيت غير موجود: &e" + name));
                else { player.teleport(location); player.sendMessage(plugin.message("&aتم نقلك إلى البيت &e" + name + "&a.")); }
            }
            case "delhome" -> {
                if (homes.remove(name) == null) player.sendMessage(plugin.message("&cالبيت غير موجود: &e" + name));
                else { plugin.saveData(); player.sendMessage(plugin.message("&aتم حذف البيت &e" + name + "&a.")); }
            }
            case "homes" -> gui.openHomes(player);
            default -> player.sendMessage(plugin.message("&cأمر غير معروف."));
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1 || !(sender instanceof Player player)) return List.of();
        String start = args[0].toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String home : plugin.getHomes(player.getUniqueId()).keySet()) if (home.startsWith(start)) result.add(home);
        return result;
    }
}
