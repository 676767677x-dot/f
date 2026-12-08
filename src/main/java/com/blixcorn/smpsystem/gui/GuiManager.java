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
import java.util.function.Consumer;

/** Player-facing menu hub. */
public final class GuiManager implements Listener, CommandExecutor {
    private final BlixCornSMP plugin;
    public GuiManager(BlixCornSMP plugin){this.plugin=plugin;}
    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args){if(!(sender instanceof Player p)){sender.sendMessage(plugin.message("&cPlayers only."));return true;}openMain(p);return true;}
    public void openHomes(Player p){List<Map.Entry<String,org.bukkit.Location>> homes=new ArrayList<>(plugin.getHomes(p.getUniqueId()).entrySet());homes.sort(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER));Menu menu=menu("&6Homes",54);fill(menu);int[] slots=slots();for(int i=0;i<Math.min(homes.size(),slots.length);i++){var home=homes.get(i);if(home.getValue()==null)continue;button(menu,slots[i],Material.RED_BED,"&a"+home.getKey(),"&7World: &f"+(home.getValue().getWorld()==null?"unknown":home.getValue().getWorld().getName()),"&eClick to teleport",p2->{p2.closeInventory();p2.performCommand("home "+home.getKey());});}button(menu,45,Material.ARROW,"&7Back",p2->openMain(p2));button(menu,49,Material.OAK_SIGN,"&aSet home",p2->{p2.closeInventory();p2.performCommand("sethome");});p.openInventory(menu.inventory);}
    private void openMain(Player p){Menu menu=menu("&6BlixCorn SMP",54);fill(menu);button(menu,10,Material.RED_BED,"&cHomes",p2->openHomes(p2));button(menu,12,Material.EMERALD,"&aShop",p2->{p2.closeInventory();p2.performCommand("shop");});button(menu,14,Material.ENDER_PEARL,"&dPlayers / TPA",p2->{p2.closeInventory();p2.performCommand("tpa");});button(menu,16,Material.GOLD_INGOT,"&6Balance: &e"+plugin.formatMoney(plugin.getBalance(p)),p2->{p2.closeInventory();p2.performCommand("balance");});button(menu,28,Material.COMPASS,"&bRandom teleport",p2->{p2.closeInventory();p2.performCommand("rtp");});button(menu,30,Material.BEACON,"&eSpawn",p2->{p2.closeInventory();p2.performCommand("spawn");});button(menu,32,Material.CHEST,"&aDaily reward",p2->{p2.closeInventory();p2.performCommand("daily");});button(menu,49,Material.BARRIER,"&cClose",Player::closeInventory);p.openInventory(menu.inventory);}
    private Menu menu(String title,int size){Menu m=new Menu();m.inventory=Bukkit.createInventory(m,size,color("&8&lBLIXCORN &7» "+title));return m;}
    private void fill(Menu m){ItemStack pane=item(Material.BLACK_STAINED_GLASS_PANE," ");for(int i=0;i<m.inventory.getSize();i++)m.inventory.setItem(i,pane);}
    private void button(Menu m,int slot,Material material,String name,Consumer<Player> action){button(m,slot,material,name,new String[0],action);}
    private void button(Menu m,int slot,Material material,String name,String lore,Consumer<Player> action){button(m,slot,material,name,new String[]{lore},action);}
    private void button(Menu m,int slot,Material material,String name,String lore1,String lore2,Consumer<Player> action){button(m,slot,material,name,new String[]{lore1,lore2},action);}
    private void button(Menu m,int slot,Material material,String name,String[] lore,Consumer<Player> action){m.inventory.setItem(slot,item(material,name,lore));m.actions.put(slot,action);}
    private ItemStack item(Material material,String name,String...lore){ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();meta.setDisplayName(color(name));if(lore.length>0)meta.setLore(Arrays.stream(lore).map(this::color).toList());stack.setItemMeta(meta);return stack;}
    private int[] slots(){return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};}
    @EventHandler public void onClick(InventoryClickEvent e){if(!(e.getView().getTopInventory().getHolder() instanceof Menu m))return;e.setCancelled(true);if(e.getClickedInventory()!=e.getView().getTopInventory()||!(e.getWhoClicked() instanceof Player p))return;Consumer<Player> action=m.actions.get(e.getRawSlot());if(action!=null)action.accept(p);}
    @EventHandler public void onDrag(InventoryDragEvent e){if(e.getView().getTopInventory().getHolder() instanceof Menu)e.setCancelled(true);}
    private String color(String s){return org.bukkit.ChatColor.translateAlternateColorCodes('&',s==null?"":s);}
    private static final class Menu implements InventoryHolder{Inventory inventory;final Map<Integer,Consumer<Player>>actions=new HashMap<>();public Inventory getInventory(){return inventory;}}
}
