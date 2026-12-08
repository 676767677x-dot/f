package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class TpaCommand implements CommandExecutor {
    private final BlixCornSMP plugin; public TpaCommand(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}String name=command.getName().toLowerCase();if(name.equals("tpaccept")||name.equals("tpdeny")){BlixCornSMP.TpaRequest r=plugin.getTpaRequests().get(p.getUniqueId());if(r==null||r.expiresAt()<System.currentTimeMillis()){plugin.getTpaRequests().remove(p.getUniqueId());p.sendMessage("No pending request.");return true;}Player requester=Bukkit.getPlayer(r.requester());plugin.getTpaRequests().remove(p.getUniqueId());if(requester==null){p.sendMessage("Requester offline.");return true;}if(name.equals("tpdeny")){p.sendMessage("Request denied.");requester.sendMessage("Your request was denied.");return true;}if(r.here())requester.teleport(p);else p.teleport(requester);p.sendMessage("Teleport request accepted.");requester.sendMessage("Teleport request accepted.");return true;}if(args.length!=1){p.sendMessage("Usage: /"+name+" <player>");return true;}Player target=Bukkit.getPlayerExact(args[0]);if(target==null||target.equals(p)){p.sendMessage("Invalid player.");return true;}long seconds=plugin.getConfig().getLong("tpa.expire-seconds",60);plugin.getTpaRequests().put(target.getUniqueId(),new BlixCornSMP.TpaRequest(p.getUniqueId(),target.getUniqueId(),name.equals("tpahere"),System.currentTimeMillis()+seconds*1000L));p.sendMessage("Teleport request sent.");target.sendMessage(p.getName()+" sent a teleport request. Use /tpaccept or /tpdeny.");return true;}
}
