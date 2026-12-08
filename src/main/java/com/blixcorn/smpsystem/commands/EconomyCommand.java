package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

public class EconomyCommand implements CommandExecutor {
    private final BlixCornSMP plugin;

    public EconomyCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("&cPlayers only."));
            return true;
        }
        if (command.getName().equalsIgnoreCase("balance")) {
            player.sendMessage(plugin.message("&6Balance: &e" + plugin.formatMoney(plugin.getBalance(player))));
            return true;
        }
        if (args.length < 2) {
            player.sendMessage(plugin.message("&cUsage: /pay <player> <amount>"));
            return true;
        }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(plugin.message("&cPlayer not found."));
            return true;
        }
        double amount;
        try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException e) {
            player.sendMessage(plugin.message("&cInvalid amount."));
            return true;
        }
        if (amount <= 0) {
            player.sendMessage(plugin.message("&cAmount must be positive."));
            return true;
        }
        if (plugin.getBalance(player) < amount) {
            player.sendMessage(plugin.message("&cYou do not have enough money."));
            return true;
        }
        plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) - amount);
        plugin.setBalance(target.getUniqueId(), plugin.getBalance(target) + amount);
        player.sendMessage(plugin.message("&aSent &e" + plugin.formatMoney(amount) + " &ato " + target.getName()));
        target.sendMessage(plugin.message("&aReceived &e" + plugin.formatMoney(amount) + " &afrom " + player.getName()));
        plugin.saveData();
        return true;
    }
}
