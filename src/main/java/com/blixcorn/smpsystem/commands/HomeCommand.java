package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import com.blixcorn.smpsystem.gui.GuiManager;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import java.util.*;

public final class HomeCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin; private final GuiManager gui;
    public HomeCommand(BlixCornSMP plugin, GuiManager gui){this.plugin=plugin;this.gui=gui;}
    public HomeCommand(BlixCornSMP plugin){this(plugin,null);}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}String name=args.length==0?plugin.getConfig().getString("homes.default-name","home"):args[0].toLowerCase(Locale.ROOT);String cmd=command.getName().toLowerCase(Locale.ROOT);
        if((cmd.equals("home")||cmd.equals("homes"))&&args.length==0&&gui!=null){gui.openHomes(p);return true;}Map<String,Location> homes=plugin.getHomes(p.getUniqueId());
        switch(cmd){case"sethome"-> {int limit=plugin.getConfig().getInt("homes.max-homes",plugin.getConfig().getInt("max-homes",10));if(!name.matches("[A-Za-z0-9_-]{1,24}")){p.sendMessage("Invalid home name.");return true;}if(homes.size()>=limit&&!homes.containsKey(name)){p.sendMessage("Home limit reached.");return true;}homes.put(name,p.getLocation());plugin.saveData();p.sendMessage("Home saved: "+name);}case"home"-> {Location loc=homes.get(name);if(loc==null||loc.getWorld()==null)p.sendMessage("Unknown home: "+name);else{p.teleport(loc);p.sendMessage("Teleported to "+name+".");}}case"delhome"-> {if(homes.remove(name)==null)p.sendMessage("Unknown home: "+name);else{plugin.saveData();p.sendMessage("Home deleted: "+name);}}}
        return true;
    }
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){if(args.length!=1||!(sender instanceof Player p))return List.of();String start=args[0].toLowerCase(Locale.ROOT);List<String> result=new ArrayList<>();for(String h:plugin.getHomes(p.getUniqueId()).keySet())if(h.toLowerCase(Locale.ROOT).startsWith(start))result.add(h);return result;}
}
