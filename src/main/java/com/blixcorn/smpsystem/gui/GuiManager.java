package com.blixcorn.smpsystem/gui;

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
import java.util.function.Consumer;

public final class GuiManager implements Listener, CommandExecutor {
    private final BlixCornSMP plugin; public GuiManager(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage("Players only.");return true;}openMain(p);return true;}
    public void openHomes(Player p){Menu m=menu("Homes",54);fill(m);List<Map.Entry<String,org.bukkit.Location>> homes=new ArrayList<>(plugin.getHomes(p.getUniqueId()).entrySet());int[] slots=slots();for(int i=0;i<Math.min(homes.size(),slots.length);i++){var home=homes.get(i);button(m,slots[i],Material.RED_BED,"&a"+home.getKey(),p2->{p2.closeInventory();p2.performCommand("home "+home.getKey());});}button(m,45,Material.ARROW,"&7Back",this::openMain);button(m,49,Material.OAK_SIGN,"&aSet home",p2->{p2.closeInventory();p2.performCommand("sethome");});p.openInventory(m.inventory);}
    private void openMain(Player p){Menu m=menu("Main Menu",54);fill(m);button(m,10,Material.RED_BED,"&cHomes",this::openHomes);button(m,12,Material.EMERALD,"&aShop",p2->{p2.closeInventory();p2.performCommand("shop");});button(m,14,Material.ENDER_PEARL,"&dPlayers / TPA",p2->{p2.closeInventory();p2.performCommand("tpa");});button(m,16,Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p)),p2->{p2.closeInventory();p2.performCommand("balance");});button(m,28,Material.COMPASS,"&bRandom teleport",p2->{p2.closeInventory();p2.performCommand("rtp");});button(m,30,Material.BEACON,"&eSpawn",p2->{p2.closeInventory();p2.performCommand("spawn");});button(m,32,Material.CHEST,"&aDaily reward",p2->{p2.closeInventory();p2.performCommand("daily");});button(m,49,Material.BARRIER,"&cClose",Player::closeInventory);p.openInventory(m.inventory);}
    private Menu menu(String title,int size){Menu m=new Menu();m.inventory=Bukkit.createInventory(m,size,color("&8&lBLIXCORN &7» &f"+title));return m;}
    private void fill(Menu m){ItemStack pane=item(Material.BLACK_STAINED_GLASS_PANE," ");for(int i=0;i<m.inventory.getSize();i++)m.inventory.setItem(i,pane);}
    private void button(Menu m,int slot,Material material,String title,Consumer<Player> action){m.inventory.setItem(slot,item(material,title));m.actions.put(slot,action);}
    private ItemStack item(Material material,String title){ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();meta.setDisplayName(color(title));stack.setItemMeta(meta);return stack;}
    private int[] slots(){return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};}
    @EventHandler public void onClick(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory()||!(e.getWhoClicked() instanceof Player p))return;Consumer<Player> a=m.actions.get(e.getRawSlot());if(a!=null)a.accept(p);}
    @EventHandler public void onDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    private String color(String text){return org.bukkit.ChatColor.translateAlternateColorCodes('&',text==null?"":text);}
    private static final class Menu implements InventoryHolder{Inventory inventory;final Map<Integer,Consumer<Player>>actions=new HashMap<>();public Inventory getInventory(){return inventory;}}
}
