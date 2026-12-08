package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import java.util.*;

/** Live management of the shop catalogue stored in config.yml. */
public final class ShopAdminCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;
    public ShopAdminCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("blixcorn.shop.admin") && !sender.hasPermission("blixcorn.admin") && !sender.isOp()) { sender.sendMessage(plugin.message("&cYou do not have permission.")); return true; }
        if (args.length == 0) { help(sender); return true; }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> { plugin.reloadConfig(); sender.sendMessage(plugin.message("&aShop configuration reloaded.")); }
            case "list" -> {
                List<Map<?, ?>> items = plugin.getConfig().getMapList("shop.items");
                if (items.isEmpty()) { sender.sendMessage(plugin.message("&7The shop is empty.")); return true; }
                sender.sendMessage(plugin.message("&6&lSHOP ITEMS &8(" + items.size() + ")"));
                for (Map<?, ?> row : items) sender.sendMessage(plugin.message("&7- &f" + row.get("material") + " &8| &aBuy: &e" + value(row,"buy",0) + " &8| &cSell: &e" + value(row,"sell",0) + " &8| &7Amount: &f" + value(row,"amount",1) + " &8| &7Category: &f" + value(row,"category","General")));
            }
            case "add" -> {
                if (args.length < 4) { sender.sendMessage(plugin.message("&c/shopadmin add <MATERIAL> <buy> <sell> [amount] [category] [name]")); return true; }
                Material material = parseMaterial(args[1], sender); if (material == null) return true;
                Double buy = parsePrice(args[2], sender), sell = parsePrice(args[3], sender); if (buy == null || sell == null) return true;
                int amount = args.length > 4 ? parseAmount(args[4], sender) : 1; if (amount < 1) return true;
                String category = args.length > 5 ? args[5] : "General";
                String displayName = args.length > 6 ? String.join(" ", Arrays.copyOfRange(args, 6, args.length)) : pretty(material.name());
                List<Map<String,Object>> rows = copyItems();
                if (rows.stream().anyMatch(row -> material.name().equalsIgnoreCase(String.valueOf(row.get("material"))))) { sender.sendMessage(plugin.message("&cThat item already exists.")); return true; }
                Map<String,Object> row = new LinkedHashMap<>(); row.put("material",material.name()); row.put("buy",buy); row.put("sell",sell); row.put("amount",amount); row.put("category",category); row.put("name","&f"+displayName); rows.add(row);
                plugin.getConfig().set("shop.items",rows); save(sender,"&aAdded &f"+material.name()+" &ato the shop.");
            }
            case "remove", "delete" -> {
                if (args.length != 2) { sender.sendMessage(plugin.message("&c/shopadmin remove <MATERIAL>")); return true; }
                Material material = parseMaterial(args[1],sender); if(material==null)return true;
                List<Map<String,Object>> rows=copyItems(); boolean removed=rows.removeIf(row->material.name().equalsIgnoreCase(String.valueOf(row.get("material"))));
                if(!removed){sender.sendMessage(plugin.message("&cThat item is not in the shop."));return true;} plugin.getConfig().set("shop.items",rows);save(sender,"&aRemoved &f"+material.name()+" &afrom the shop.");
            }
            case "setprice", "price" -> {
                if(args.length!=4){sender.sendMessage(plugin.message("&c/shopadmin setprice <MATERIAL> <buy> <sell>"));return true;}
                Material material=parseMaterial(args[1],sender);if(material==null)return true;Double buy=parsePrice(args[2],sender),sell=parsePrice(args[3],sender);if(buy==null||sell==null)return true;
                Map<String,Object> row=findItem(material.name());if(row==null){sender.sendMessage(plugin.message("&cItem not found."));return true;}row.put("buy",buy);row.put("sell",sell);write(sender,"&aUpdated prices for &f"+material.name());
            }
            case "setcategory" -> {
                if(args.length!=3){sender.sendMessage(plugin.message("&c/shopadmin setcategory <MATERIAL> <category>"));return true;}
                Material material=parseMaterial(args[1],sender);if(material==null)return true;Map<String,Object> row=findItem(material.name());if(row==null){sender.sendMessage(plugin.message("&cItem not found."));return true;}row.put("category",args[2]);write(sender,"&aUpdated category for &f"+material.name());
            }
            default -> help(sender);
        }
        return true;
    }
    private Object value(Map<?,?> row,String key,Object fallback){Object v=row.get(key);return v==null?fallback:v;}
    private List<Map<String,Object>> copyItems(){List<Map<String,Object>> out=new ArrayList<>();for(Map<?,?> row:plugin.getConfig().getMapList("shop.items")){Map<String,Object> c=new LinkedHashMap<>();row.forEach((k,v)->c.put(String.valueOf(k),v));out.add(c);}return out;}
    private Map<String,Object> findItem(String material){for(Map<String,Object> row:copyItems())if(material.equalsIgnoreCase(String.valueOf(row.get("material"))))return row;return null;}
    private void write(CommandSender sender,String message){plugin.getConfig().set("shop.items",copyItems());save(sender,message);}
    private void save(CommandSender sender,String message){try{plugin.saveConfig();sender.sendMessage(plugin.message(message));}catch(RuntimeException ex){sender.sendMessage(plugin.message("&cCould not save config.yml: "+ex.getMessage()));}}
    private Material parseMaterial(String input,CommandSender sender){try{return Material.valueOf(input.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){sender.sendMessage(plugin.message("&cUnknown material: "+input));return null;}}
    private Double parsePrice(String input,CommandSender sender){try{double n=Double.parseDouble(input);if(Double.isFinite(n)&&n>=0)return n;}catch(NumberFormatException ignored){}sender.sendMessage(plugin.message("&cPrice must be a non-negative number."));return null;}
    private int parseAmount(String input,CommandSender sender){try{int n=Integer.parseInt(input);if(n>=1&&n<=64)return n;}catch(NumberFormatException ignored){}sender.sendMessage(plugin.message("&cAmount must be between 1 and 64."));return 0;}
    private String pretty(String raw){StringJoiner out=new StringJoiner(" ");for(String s:raw.toLowerCase(Locale.ROOT).split("_"))if(!s.isEmpty())out.add(Character.toUpperCase(s.charAt(0))+s.substring(1));return out.toString();}
    private void help(CommandSender s){for(String line:List.of("&6&lSHOP ADMIN","&e/shopadmin list","&e/shopadmin add <MATERIAL> <buy> <sell> [amount] [category] [name]","&e/shopadmin remove <MATERIAL>","&e/shopadmin setprice <MATERIAL> <buy> <sell>","&e/shopadmin setcategory <MATERIAL> <category>","&e/shopadmin reload"))s.sendMessage(plugin.message(line));}
    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args){if(args.length==1)return filter(List.of("list","add","remove","setprice","setcategory","reload"),args[0]);if(args.length==2&&List.of("add","remove","setprice","setcategory").contains(args[0].toLowerCase(Locale.ROOT))){List<String> names=new ArrayList<>();for(Material m:Material.values())if(m.isItem())names.add(m.name());return filter(names,args[1]).stream().limit(100).toList();}return List.of();}
    private List<String> filter(List<String> values,String start){return values.stream().filter(v->v.toLowerCase(Locale.ROOT).startsWith(start.toLowerCase(Locale.ROOT))).toList();}
}
