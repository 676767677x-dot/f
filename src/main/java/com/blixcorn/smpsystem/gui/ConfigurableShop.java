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

/** Shop UI with safe catalogue parsing and category navigation. */
public final class ConfigurableShop implements Listener, CommandExecutor {
    private final BlixCornSMP plugin;
    public ConfigurableShop(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}openCategories(p);return true;}
    private void openCategories(Player p){Menu menu=new Menu();Inventory inv=Bukkit.createInventory(menu,54,color(plugin.getConfig().getString("shop.title","&8&lBLIXCORN &7» &6Shop")));menu.inventory=inv;frame(inv);List<String> categories=new ArrayList<>(plugin.getConfig().getStringList("shop.categories"));for(Map<?,?> row:plugin.getConfig().getMapList("shop.items")){String category=value(row,"category","General");if(categories.stream().noneMatch(c->c.equalsIgnoreCase(category)))categories.add(category);}int[] slots=slots();int i=0;for(String category:categories){if(i>=slots.length)break;String key=category.toLowerCase(Locale.ROOT);Material icon=parse(plugin.getConfig().getString("shop.category-icons."+key,"CHEST"),Material.CHEST);inv.setItem(slots[i],named(icon,plugin.getConfig().getString("shop.category-names."+key,"&6&l"+category),"&7Click to browse"));menu.categories.put(slots[i++],category);}inv.setItem(49,named(Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p))));p.openInventory(inv);}
    private void openItems(Player p,String category){Menu menu=new Menu();menu.category=category;Inventory inv=Bukkit.createInventory(menu,54,color(plugin.getConfig().getString("shop.title","&8&lBLIXCORN &7» &6Shop")+" &8| &e"+category));menu.inventory=inv;frame(inv);int[] slots=slots();int i=0;for(Map<?,?> row:plugin.getConfig().getMapList("shop.items")){if(!category.equalsIgnoreCase(value(row,"category","General"))||i>=slots.length)continue;Material material=parse(value(row,"material","AIR"),null);if(material==null)continue;int amount=integer(row,"amount",1);double buy=decimal(row,"buy",0),sell=decimal(row,"sell",0);ItemStack stack=new ItemStack(material,amount);ItemMeta meta=stack.getItemMeta();meta.setDisplayName(color(value(row,"name",material.name())));meta.setLore(List.of(color("&aLeft-click: Buy &e"+plugin.formatMoney(buy)),color("&cRight-click: Sell &e"+plugin.formatMoney(sell))));stack.setItemMeta(meta);int slot=slots[i++];inv.setItem(slot,stack);menu.offers.put(slot,new Offer(material,amount,buy,sell));}inv.setItem(45,named(Material.ARROW,"&7Back"));inv.setItem(49,named(Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p))));p.openInventory(inv);}
    @EventHandler public void onClick(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Menu menu))return;e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory()||!(e.getWhoClicked() instanceof Player p))return;int slot=e.getRawSlot();if(menu.category==null){String category=menu.categories.get(slot);if(category!=null)openItems(p,category);return;}if(slot==45){openCategories(p);return;}Offer offer=menu.offers.get(slot);if(offer==null)return;if(e.isLeftClick()&&plugin.getConfig().getBoolean("shop.buy-left-click",true)){if(plugin.getBalance(p)<offer.buy){p.sendMessage(color(plugin.getConfig().getString("shop.no-funds-message","&cNot enough money.")));return;}plugin.setBalance(p.getUniqueId(),plugin.getBalance(p)-offer.buy);p.getInventory().addItem(new ItemStack(offer.material,offer.amount)).values().forEach(x->p.getWorld().dropItemNaturally(p.getLocation(),x));p.sendMessage(color(plugin.getConfig().getString("shop.bought-message","&aBought &e{amount}x {item} &afor &e{price}").replace("{amount}",String.valueOf(offer.amount)).replace("{item}",offer.material.name()).replace("{price}",plugin.formatMoney(offer.buy))));}else if(e.isRightClick()&&plugin.getConfig().getBoolean("shop.sell-right-click",true)){ItemStack request=new ItemStack(offer.material,offer.amount);if(!p.getInventory().containsAtLeast(request,offer.amount)){p.sendMessage(color(plugin.getConfig().getString("shop.no-items-message","&cNot enough items.")));return;}p.getInventory().removeItem(request);plugin.setBalance(p.getUniqueId(),plugin.getBalance(p)+offer.sell);p.sendMessage(color(plugin.getConfig().getString("shop.sold-message","&aSold &e{amount}x {item} &afor &e{price}").replace("{amount}",String.valueOf(offer.amount)).replace("{item}",offer.material.name()).replace("{price}",plugin.formatMoney(offer.sell))));}else return;plugin.saveData();openItems(p,menu.category);}
    @EventHandler public void onDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    private void frame(Inventory inv){Material frame=parse(plugin.getConfig().getString("shop.frame-material","BLACK_STAINED_GLASS_PANE"),Material.BLACK_STAINED_GLASS_PANE);ItemStack pane=named(frame," ");for(int i=0;i<inv.getSize();i++)inv.setItem(i,pane);}
    private Material parse(String value,Material fallback){try{return Material.valueOf(value.toUpperCase(Locale.ROOT));}catch(RuntimeException ex){return fallback;}}
    private int integer(Map<?,?> row,String key,int fallback){try{return Math.max(1,Math.min(64,Integer.parseInt(value(row,key,String.valueOf(fallback)))));}catch(NumberFormatException ex){return fallback;}}
    private double decimal(Map<?,?> row,String key,double fallback){try{double n=Double.parseDouble(value(row,key,String.valueOf(fallback)));return Double.isFinite(n)&&n>=0?n:fallback;}catch(NumberFormatException ex){return fallback;}}
    private String value(Map<?,?> row,String key,String fallback){Object value=row.get(key);return value==null?fallback:String.valueOf(value);}
    private ItemStack named(Material material,String title,String...lore){ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();meta.setDisplayName(color(title));if(lore.length>0)meta.setLore(Arrays.stream(lore).map(this::color).toList());stack.setItemMeta(meta);return stack;}
    private int[] slots(){return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};}
    private String color(String text){return org.bukkit.ChatColor.translateAlternateColorCodes('&',text==null?"":text);}
    private record Offer(Material material,int amount,double buy,double sell){}
    private static final class Menu implements InventoryHolder{Inventory inventory;String category;final Map<Integer,String>categories=new HashMap<>();final Map<Integer,Offer>offers=new HashMap<>();public Inventory getInventory(){return inventory;}}
}
