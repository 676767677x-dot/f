package com.blixcorn.smpsystem.gui;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.*;

/** Inventory-based shop catalogue with category navigation. */
public final class ConfigurableShop implements Listener, CommandExecutor {
    private final BlixCornSMP plugin;
    public ConfigurableShop(BlixCornSMP plugin) { this.plugin = plugin; }
    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage(color("&cPlayers only.")); return true; }
        openCategories(p); return true;
    }
    private void openCategories(Player p) {
        Menu holder = new Menu(); Inventory inv = Bukkit.createInventory(holder, 54, color(plugin.getConfig().getString("shop.title", "&8&lBLIXCORN &7» &6Shop"))); holder.inv=inv;
        frame(inv); List<String> categories = new ArrayList<>(plugin.getConfig().getStringList("shop.categories"));
        for (Map<?,?> row:plugin.getConfig().getMapList("shop.items")) { String c=String.valueOf(row.getOrDefault("category","General")); if(categories.stream().noneMatch(x->x.equalsIgnoreCase(c))) categories.add(c); }
        int[] slots=slots(); int index=0;
        for(String category:categories) { if(index>=slots.length) break; Material icon=Material.CHEST; String path="shop.category-icons."+category.toLowerCase(Locale.ROOT); try{icon=Material.valueOf(plugin.getConfig().getString(path,"CHEST").toUpperCase(Locale.ROOT));}catch(Exception ignored){} final String selected=category; inv.setItem(slots[index], named(icon, plugin.getConfig().getString("shop.category-names."+category.toLowerCase(Locale.ROOT), "&6&l"+category), "&7Click to browse")); holder.actions.put(slots[index++],()->openItems(p,selected)); }
        inv.setItem(49,named(Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p)))); p.openInventory(inv);
    }
    private void openItems(Player p,String category) {
        Menu holder=new Menu(); Inventory inv=Bukkit.createInventory(holder,54,color(plugin.getConfig().getString("shop.title","&8&lBLIXCORN &7» &6Shop")+" &8| &e"+category));holder.inv=inv;frame(inv);
        List<Map<?,?>> rows=plugin.getConfig().getMapList("shop.items"); int[] slots=slots(); int index=0;
        for(Map<?,?> row:rows){if(!category.equalsIgnoreCase(String.valueOf(row.getOrDefault("category","General"))))continue;if(index>=slots.length)break;
            try{Material m=Material.valueOf(String.valueOf(row.get("material")).toUpperCase(Locale.ROOT));int amount=Math.max(1,Math.min(64,Integer.parseInt(String.valueOf(row.getOrDefault("amount",1)))));double buy=Double.parseDouble(String.valueOf(row.getOrDefault("buy",0))),sell=Double.parseDouble(String.valueOf(row.getOrDefault("sell",0)));String name=String.valueOf(row.getOrDefault("name",m.name()));ItemStack item=new ItemStack(m,amount);ItemMeta meta=item.getItemMeta();meta.setDisplayName(color(name));meta.setLore(List.of(color("&aLeft-click: Buy &e"+plugin.formatMoney(buy)),color("&cRight-click: Sell &e"+plugin.formatMoney(sell))));item.setItemMeta(meta);inv.setItem(slots[index],item);holder.offers.put(slots[index],new Offer(m,amount,buy,sell));holder.actions.put(slots[index],()->{});index++;}catch(Exception ex){plugin.getLogger().warning("Invalid shop entry: "+row);}}
        inv.setItem(45,named(Material.ARROW,"&7Back"));holder.actions.put(45,()->openCategories(p)); inv.setItem(49,named(Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p))));p.openInventory(inv);
    }
    @EventHandler public void click(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu))return;e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory()||!(e.getWhoClicked() instanceof Player p))return;int slot=e.getRawSlot();if(slot==45){Runnable back=menu.actions.get(slot);if(back!=null)back.run();return;}Offer offer=menu.offers.get(slot);if(offer==null)return;
        if(e.isLeftClick()){double cost=offer.buy;if(plugin.getBalance(p)<cost){p.sendMessage(color(plugin.getConfig().getString("shop.no-funds-message","&cNot enough money.")));return;}plugin.setBalance(p.getUniqueId(),plugin.getBalance(p)-cost);p.getInventory().addItem(new ItemStack(offer.material,offer.amount)).values().forEach(x->p.getWorld().dropItemNaturally(p.getLocation(),x));p.sendMessage(color(plugin.getConfig().getString("shop.bought-message","&aBought &e{amount}x {item} &afor &e{price}").replace("{amount}",String.valueOf(offer.amount)).replace("{item}",offer.material.name()).replace("{price}",plugin.formatMoney(cost))));}
        else if(e.isRightClick()){ItemStack requested=new ItemStack(offer.material,offer.amount);if(!p.getInventory().containsAtLeast(requested,offer.amount)){p.sendMessage(color(plugin.getConfig().getString("shop.no-items-message","&cNot enough items.")));return;}p.getInventory().removeItem(requested);plugin.setBalance(p.getUniqueId(),plugin.getBalance(p)+offer.sell);p.sendMessage(color(plugin.getConfig().getString("shop.sold-message","&aSold &e{amount}x {item} &afor &e{price}").replace("{amount}",String.valueOf(offer.amount)).replace("{item}",offer.material.name()).replace("{price}",plugin.formatMoney(offer.sell))));}
        plugin.saveData();openItems(p,menu.category);
    }
    @EventHandler public void drag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    private void frame(Inventory inv){Material mat;try{mat=Material.valueOf(plugin.getConfig().getString("shop.frame-material","BLACK_STAINED_GLASS_PANE").toUpperCase(Locale.ROOT));}catch(Exception ex){mat=Material.BLACK_STAINED_GLASS_PANE;}ItemStack pane=named(mat," ");for(int i=0;i<inv.getSize();i++)inv.setItem(i,pane);}
    private ItemStack named(Material m,String name,String...lore){ItemStack s=new ItemStack(m);ItemMeta meta=s.getItemMeta();meta.setDisplayName(color(name));if(lore.length>0)meta.setLore(Arrays.stream(lore).map(this::color).toList());s.setItemMeta(meta);return s;}
    private int[] slots(){return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};}
    private String color(String s){return org.bukkit.ChatColor.translateAlternateColorCodes('&',s==null?"":s);}
    private static final class Offer{final Material material;final int amount;final double buy,sell;Offer(Material m,int a,double b,double s){material=m;amount=a;buy=b;sell=s;}}
    private static final class Menu implements InventoryHolder{Inventory inv;String category;final Map<Integer,Runnable>actions=new HashMap<>();final Map<Integer,Offer>offers=new HashMap<>();public Inventory getInventory(){return inv;}}
}
