package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Legacy command handler retained for source compatibility; MegaSystems owns active utility commands. */
public final class SystemCommand implements CommandExecutor, Listener {
    public static final List<String> COMMANDS = List.of();
    private final BlixCornSMP plugin;
    private final File file;
    private final org.bukkit.configuration.file.YamlConfiguration data;
    public SystemCommand(BlixCornSMP plugin){this.plugin=plugin;this.file=new File(plugin.getDataFolder(),"systems.yml");this.data=org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(file);}
    @EventHandler public void onDeath(PlayerDeathEvent event){data.set("back."+event.getEntity().getUniqueId(),event.getEntity().getLocation());save();}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){sender.sendMessage(plugin.message("&cThis legacy command handler is inactive."));return true;}
    private void save(){try{data.save(file);}catch(IOException ex){plugin.getLogger().warning("Could not save systems.yml: "+ex.getMessage());}}
}
