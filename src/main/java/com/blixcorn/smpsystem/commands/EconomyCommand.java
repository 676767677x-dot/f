package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class EconomyCommand implements CommandExecutor {
    private final BlixCornSMP plugin;

    public EconomyCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message(plugin.getConfigString("language.players-only"))); return true; }
        if (command.getName().equalsIgnoreCase("balance")) {
            player.sendMessage(plugin.message(plugin.getConfigString("economy.balance-format").replace("{amount}", plugin.formatMoney(plugin.getBalance(player)))));
            return true;
        }
        if (args.length < 2) { player.sendMessage(plugin.message("&cUsage: /pay <player> <amount>")); return true; }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) { player.sendMessage(plugin.message(plugin.getConfigString("language.unknown-player"))); return true; }
        if (target.equals(player)) { player.sendMessage(plugin.message(plugin.getConfigString("economy.self-pay-message"))); return true; }
        double amount;
        try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException ex) { player.sendMessage(plugin.message(plugin.getConfigString("economy.invalid-amount-message"))); return true; }
        if (amount <= 0) { player.sendMessage(plugin.message(plugin.getConfigString("economy.invalid-amount-message"))); return true; }
        if (plugin.getBalance(player) < amount) { player.sendMessage(plugin.message(plugin.getConfigString("economy.insufficient-funds-message"))); return true; }
        plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) - amount);
        plugin.setBalance(target.getUniqueId(), plugin.getBalance(target) + amount);
        player.sendMessage(plugin.message(plugin.getConfigString("economy.pay-format").replace("{amount}", plugin.formatMoney(amount)).replace("{player}", target.getName())));
        target.sendMessage(plugin.message(plugin.getConfigString("economy.receive-format").replace("{amount}", plugin.formatMoney(amount)).replace("{player}", player.getName())));
        plugin.saveData();
        return true;
    }
}
