package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import java.util.*;

public final class ShopAdminCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;
    public ShopAdminCommand(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        if(!sender.hasPermission("blixcorn.shop.admin")&&!sender.hasPermission("blixcorn.admin")&&!sender.isOp()){sender.sendMessage("No permission.");return true;}
        if(args.length==0){help(sender);return true;}switch(args[0].toLowerCase(Locale.ROOT)){case"list"->list(sender);case"reload"->{plugin.reloadConfig();sender.sendMessage("Shop reloaded.");}case"remove"->{if(args.length!=2){sender.sendMessage("Usage: /shopadmin remove <MATERIAL>");return true;}remove(sender,args[1]);}case"setprice"->{if(args.length!=4){sender.sendMessage("Usage: /shopadmin setprice <MATERIAL> <buy> <sell>");return true;}setPrice(sender,args[1],args[2],args[3]);}default->help(sender);}return true;
    }
    private void list(CommandSender sender){List<Map<?,?>> rows=plugin.getConfig().getMapList("shop.items");sender.sendMessage("&6SHOP ITEMS");for(Map<?,?> row:rows)sender.sendMessage("&f"+row.get("material")+" &7buy="+row.get("buy")+" sell="+row.get("sell"));}
    private void remove(CommandSender sender,String name){try{Material.valueOf(name.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){sender.sendMessage("Unknown material.");return;}List<Map<?,?>> rows=new ArrayList<>(plugin.getConfig().getMapList("shop.items"));boolean removed=rows.removeIf(row->name.equalsIgnoreCase(String.valueOf(row.get("material"))));if(!removed){sender.sendMessage("Item not found.");return;}plugin.getConfig().set("shop.items",rows);plugin.saveConfig();sender.sendMessage("Item removed.");}
    private void setPrice(CommandSender sender,String name,String buyText,String sellText){double buy,sell;try{buy=Double.parseDouble(buyText);sell=Double.parseDouble(sellText);}catch(NumberFormatException ex){sender.sendMessage("Invalid price.");return;}if(!Double.isFinite(buy)||!Double.isFinite(sell)||buy<0||sell<0){sender.sendMessage("Invalid price.");return;}boolean found=false;List<Map<?,?>> rows=new ArrayList<>();for(Map<?,?> original:plugin.getConfig().getMapList("shop.items")){Map<String,Object> row=new LinkedHashMap<>();original.forEach((k,v)->row.put(String.valueOf(k),v));if(name.equalsIgnoreCase(String.valueOf(row.get("material")))){row.put("buy",buy);row.put("sell",sell);found=true;}rows.add(row);}if(!found){sender.sendMessage("Item not found.");return;}plugin.getConfig().set("shop.items",rows);plugin.saveConfig();sender.sendMessage("Prices updated.");}
    private void help(CommandSender sender){sender.sendMessage("/shopadmin list");sender.sendMessage("/shopadmin remove <MATERIAL>");sender.sendMessage("/shopadmin setprice <MATERIAL> <buy> <sell>");sender.sendMessage("/shopadmin reload");}
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){if(args.length==1)return List.of("list","remove","setprice","reload").stream().filter(s->s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();if(args.length==2){List<String> names=new ArrayList<>();for(Material m:Material.values())if(m.isItem())names.add(m.name());return names.stream().filter(s->s.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).limit(100).toList();}return List.of();}
}
