package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class TpaCommand implements CommandExecutor {
    private final BlixCornSMP plugin;

    public TpaCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message(plugin.getConfigString("language.players-only"))); return true; }
        String name = command.getName().toLowerCase();
        if (name.equals("tpaccept") || name.equals("tpdeny")) {
            BlixCornSMP.TpaRequest request = plugin.getTpaRequests().get(player.getUniqueId());
            if (request == null || request.expiresAt() < System.currentTimeMillis()) {
                plugin.getTpaRequests().remove(player.getUniqueId());
                player.sendMessage(plugin.message(plugin.getConfigString("tpa.expired-message"))); return true;
            }
            Player requester = Bukkit.getPlayer(request.requester()); plugin.getTpaRequests().remove(player.getUniqueId());
            if (requester == null) { player.sendMessage(plugin.message(plugin.getConfigString("language.unknown-player"))); return true; }
            if (name.equals("tpdeny")) {
                player.sendMessage(plugin.message(plugin.getConfigString("tpa.denied-target-message")));
                requester.sendMessage(plugin.message(plugin.getConfigString("tpa.denied-requester-message"))); return true;
            }
            if (request.here()) requester.teleport(player); else player.teleport(requester);
            player.sendMessage(plugin.message(plugin.getConfigString("tpa.accepted-requester-message")));
            requester.sendMessage(plugin.message(plugin.getConfigString("tpa.accepted-requester-message"))); return true;
        }

        if (args.length != 1) { player.sendMessage(plugin.message("&cUsage: /" + name + " <player>")); return true; }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) { player.sendMessage(plugin.message(plugin.getConfigString("language.unknown-player"))); return true; }
        if (target.equals(player)) { player.sendMessage(plugin.message("&cYou cannot request yourself.")); return true; }

        long seconds = plugin.getConfig().getLong("tpa.expire-seconds", 60);
        plugin.getTpaRequests().put(target.getUniqueId(), new BlixCornSMP.TpaRequest(player.getUniqueId(), target.getUniqueId(), name.equals("tpahere"), System.currentTimeMillis() + seconds * 1000L));
        player.sendMessage(plugin.message(plugin.getConfigString("tpa.sent-message").replace("{player}", target.getName())));
        String targetMessage = name.equals("tpahere") ? plugin.getConfigString("tpa.tpahere-message") : plugin.getConfigString("tpa.target-message");
        target.sendMessage(plugin.message(targetMessage.replace("{player}", player.getName())));
        target.sendMessage(plugin.message("&7Use &a/tpaccept &7or &c/tpdeny"));
        return true;
    }
}
