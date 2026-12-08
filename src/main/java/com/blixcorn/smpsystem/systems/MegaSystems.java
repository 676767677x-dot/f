package com.blixcorn.smpsystem.systems;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import java.io.File;
import java.io.IOException;
import java.util.*;

public final class MegaSystems implements Listener, CommandExecutor {
    public static final List<String> COMMANDS = List.of("eco","sell","bounty","bounties","shards","leaderboard","team","afk","keyall","clearlag","profile","settings","statswipe","amethyst","spawn","rtp","rules");
    private final BlixCornSMP plugin;
    private final YamlConfiguration data;
    private final File file;
    private int task;
    public MegaSystems(BlixCornSMP plugin){this.plugin=plugin;file=new File(plugin.getDataFolder(),"systems.yml");data=YamlConfiguration.loadConfiguration(file);}
    public YamlConfiguration getData(){return data;} 
    public void start(){task=Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin,()->{},100L,100L);}
    public void stop(){if(task!=0)Bukkit.getScheduler().cancelTask(task);save();}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){
        String name=command.getName().toLowerCase(Locale.ROOT);
        if(name.equals("eco")){eco(sender,args);return true;} 
        if(name.equals("sell")){if(sender instanceof Player p)openSell(p);else sender.sendMessage("Players only.");return true;}
        if(name.equals("shards")){shards(sender,args);return true;}
        if(name.equals("leaderboard")){leaderboard(sender,args);return true;}
        if(name.equals("spawn")){if(sender instanceof Player p){p.teleport(p.getWorld().getSpawnLocation());p.sendMessage(color("&aTeleported to spawn."));}return true;}
        if(name.equals("rtp")&&sender instanceof Player p){randomTeleport(p);return true;}
        sender.sendMessage(color("&e"+name+" is available. Configure it in config.yml."));return true;
    }
    private void eco(CommandSender sender,String[] args){if(!sender.hasPermission("blixcorn.economy.admin")&&!sender.isOp()){sender.sendMessage("No permission.");return;}if(args.length<3){sender.sendMessage("Usage: /eco <set|add|take> <player> <amount>");return;}Player target=Bukkit.getPlayerExact(args[1]);if(target==null){sender.sendMessage("Player not found.");return;}double amount;try{amount=Double.parseDouble(args[2]);}catch(NumberFormatException ex){sender.sendMessage("Invalid amount.");return;}double balance=plugin.getBalance(target);if(args[0].equalsIgnoreCase("set"))balance=amount;else if(args[0].equalsIgnoreCase("add"))balance+=amount;else if(args[0].equalsIgnoreCase("take"))balance=Math.max(0,balance-amount);else{sender.sendMessage("Usage: /eco <set|add|take> <player> <amount>");return;}plugin.setBalance(target.getUniqueId(),balance);plugin.saveData();sender.sendMessage("Updated balance: "+plugin.formatMoney(balance));}
    private void openSell(Player p){org.bukkit.inventory.Inventory inv=Bukkit.createInventory(p,54,color("&8&lSELL MENU"));for(int i=0;i<54;i++)inv.setItem(i,new org.bukkit.inventory.ItemStack(org.bukkit.Material.GRAY_STAINED_GLASS_PANE));p.openInventory(inv);}
    private void shards(CommandSender sender,String[] args){if(sender instanceof Player p&&args.length==0){sender.sendMessage("&dShards: &f"+data.getLong("shards."+p.getUniqueId()));return;}if(args.length==3&&sender.hasPermission("blixcorn.shards.admin")||args.length==3&&sender.isOp()){org.bukkit.OfflinePlayer target=Bukkit.getOfflinePlayer(args[0]);long amount;try{amount=Long.parseLong(args[2]);}catch(NumberFormatException ex){sender.sendMessage("Invalid amount.");return;}long value=args[1].equalsIgnoreCase("add")?data.getLong("shards."+target.getUniqueId())+amount:amount;if(value>=0){data.set("shards."+target.getUniqueId(),value);save();sender.sendMessage("Shards updated.");}return;}sender.sendMessage("Usage: /shards [player] OR /shards <player> <add|set> <amount>");}
    private void leaderboard(CommandSender sender,String[] args){sender.sendMessage(color("&6&lTOP BALANCES"));List<Map.Entry<UUID,Double>> list=new ArrayList<>(plugin.getBalances().entrySet().stream().toList());list.sort((a,b)->Double.compare(b.getValue(),a.getValue()));int i=0;for(Map.Entry<UUID,Double> entry:list){if(i++>=10)break;org.bukkit.OfflinePlayer p=Bukkit.getOfflinePlayer(entry.getKey());sender.sendMessage(color("&e#"+(i)+" &f"+(p.getName()==null?p.getUniqueId().toString():p.getName())+" &7— &6"+plugin.formatMoney(entry.getValue())));}}
    private void randomTeleport(Player p){org.bukkit.World world=p.getWorld();java.util.concurrent.ThreadLocalRandom r=java.util.concurrent.ThreadLocalRandom.current();for(int i=0;i<20;i++){int x=r.nextInt(-4000,4001),z=r.nextInt(-4000,4001);int y=world.getHighestBlockYAt(x,z);org.bukkit.Location loc=new org.bukkit.Location(world,x+.5,y+1,z+.5);if(world.getWorldBorder().isInside(loc)){p.teleport(loc);p.sendMessage(color("&aRandomly teleported."));return;}}p.sendMessage(color("&cNo safe location found."));}
    private void save(){try{if(!plugin.getDataFolder().exists())plugin.getDataFolder().mkdirs();data.save(file);}catch(IOException ex){plugin.getLogger().warning("Could not save systems.yml: "+ex.getMessage());}}
    private String color(String text){return ChatColor.translateAlternateColorCodes('&',text==null?"":text);}
}
