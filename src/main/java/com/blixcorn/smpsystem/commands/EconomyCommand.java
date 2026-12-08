package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class EconomyCommand implements CommandExecutor {
    private final BlixCornSMP plugin; public EconomyCommand(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}if(command.getName().equalsIgnoreCase("balance")||command.getName().equalsIgnoreCase("bal")||command.getName().equalsIgnoreCase("money")){p.sendMessage("Balance: "+plugin.formatMoney(plugin.getBalance(p)));return true;}if(args.length<2){p.sendMessage("Usage: /pay <player> <amount>");return true;}Player target=Bukkit.getPlayerExact(args[0]);if(target==null||target.equals(p)){p.sendMessage("Invalid player.");return true;}double amount;try{amount=Double.parseDouble(args[1]);}catch(NumberFormatException ex){p.sendMessage("Invalid amount.");return true;}if(!Double.isFinite(amount)||amount<=0||plugin.getBalance(p)<amount){p.sendMessage("Invalid amount or insufficient funds.");return true;}plugin.setBalance(p.getUniqueId(),plugin.getBalance(p)-amount);plugin.setBalance(target.getUniqueId(),plugin.getBalance(target)+amount);plugin.saveData();p.sendMessage("Sent "+plugin.formatMoney(amount)+" to "+target.getName());target.sendMessage("Received "+plugin.formatMoney(amount)+" from "+p.getName());return true;}
}
