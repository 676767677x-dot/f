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

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("&cPlayers only."));
            return true;
        }
        String name = command.getName().toLowerCase();
        if (name.equals("tpaccept") || name.equals("tpdeny")) {
            BlixCornSMP.TpaRequest request = plugin.getTpaRequests().get(player.getUniqueId());
            if (request == null || request.expiresAt() < System.currentTimeMillis()) {
                plugin.getTpaRequests().remove(player.getUniqueId());
                player.sendMessage(plugin.message("&cYou have no pending teleport request."));
                return true;
            }
            Player requester = Bukkit.getPlayer(request.requester());
            plugin.getTpaRequests().remove(player.getUniqueId());
            if (requester == null) {
                player.sendMessage(plugin.message("&cRequester is offline."));
                return true;
            }
            if (name.equals("tpdeny")) {
                player.sendMessage(plugin.message("&cRequest denied."));
                requester.sendMessage(plugin.message("&cTeleport request denied by " + player.getName() + "."));
                return true;
            }
            if (request.here()) requester.teleport(player);
            else player.teleport(requester);
            player.sendMessage(plugin.message("&aTeleport request accepted."));
            requester.sendMessage(plugin.message("&aTeleport request accepted."));
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(plugin.message("&cUsage: /" + name + " <player>"));
            return true;
        }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage(plugin.message("&cPlayer not found."));
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            player.sendMessage(plugin.message("&cYou cannot teleport to yourself."));
            return true;
        }
        long expire = System.currentTimeMillis() + plugin.getConfig().getInt("tpa-expire-seconds", 60) * 1000L;
        plugin.getTpaRequests().put(target.getUniqueId(), new BlixCornSMP.TpaRequest(player.getUniqueId(), target.getUniqueId(), name.equals("tpahere"), expire));
        player.sendMessage(plugin.message("&aTeleport request sent to &e" + target.getName() + "&a."));
        target.sendMessage(plugin.message("&e" + player.getName() + " &awants to " + (name.equals("tpahere") ? "teleport you to them" : "teleport to you") + "."));
        target.sendMessage(plugin.message("&7Use &a/tpaccept &7or &c/tpdeny"));
        return true;
    }
}
