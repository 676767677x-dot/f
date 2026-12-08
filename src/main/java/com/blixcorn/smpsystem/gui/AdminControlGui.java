package com.blixcorn.smpsystem.gui;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.permissions.PermissionAttachment;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Compile-safe admin control menus for the shop, feature switches, and plugin permissions. */
public final class AdminControlGui implements Listener, CommandExecutor {
    private static final List<String> PERMISSIONS = List.of("blixcorn.feed", "blixcorn.heal", "blixcorn.fly", "blixcorn.repair", "blixcorn.shop.admin", "blixcorn.economy.admin", "blixcorn.shards.admin", "blixcorn.keyall", "blixcorn.clearlag", "blixcorn.statswipe", "blixcorn.amethyst", "blixcorn.admin.gui");
    private final BlixCornSMP plugin;
    private final Map<UUID, String> prompts = new ConcurrentHashMap<>();
    private final Map<UUID, PermissionAttachment> attachments = new ConcurrentHashMap<>();

    public AdminControlGui(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(color("&cPlayers only.")); return true; }
        if (!player.isOp() && !player.hasPermission("blixcorn.admin.gui")) { player.sendMessage(color("&cYou do not have permission.")); return true; }
        openMain(player); return true;
    }

    private void openMain(Player player) {
        Menu menu = create("&c&lAdmin Panel", 27);
        button(menu, 10, Material.EMERALD, "&aShop Items", p -> openItems(p, 0));
        button(menu, 12, Material.BARREL, "&6Shop Categories", this::openCategories);
        button(menu, 14, Material.COMPARATOR, "&bSystem Toggles", this::openToggles);
        button(menu, 16, Material.NAME_TAG, "&dPlayer Permissions", p -> openPlayers(p, 0));
        button(menu, 22, Material.BARRIER, "&cClose", Player::closeInventory);
        player.openInventory(menu.inventory);
    }

    private void openCategories(Player player) {
        Menu menu = create("&6&lShop Categories", 54);
        List<String> categories = categories(); int[] slots = contentSlots();
        for (int i = 0; i < Math.min(categories.size(), slots.length); i++) {
            String category = categories.get(i);
            button(menu, slots[i], Material.CHEST, "&e" + category, p -> prompt(p, "rename:" + category, "Type the new category name. Use cancel to abort."));
        }
        button(menu, 45, Material.ARROW, "&7Back", this::openMain);
        button(menu, 49, Material.LIME_DYE, "&aAdd Category", p -> prompt(p, "add-category", "Type a category name. Use cancel to abort."));
        button(menu, 53, Material.BARRIER, "&cClose", Player::closeInventory);
        player.openInventory(menu.inventory);
    }

    private void openItems(Player player, int page) {
        Menu menu = create("&a&lShop Items &7| " + (page + 1), 54);
        List<Map<?, ?>> rows = plugin.getConfig().getMapList("shop.items"); int[] slots = contentSlots();
        int start = page * slots.length;
        for (int i = start; i < Math.min(rows.size(), start + slots.length); i++) {
            Map<?, ?> row = rows.get(i); String materialName = text(row, "material", ""); Material material = parseMaterial(materialName);
            if (material == null) continue;
            String name = text(row, "name", material.name());
            String lore = "&7" + text(row,"category","General") + " | Buy " + text(row,"buy","0") + " | Sell " + text(row,"sell","0");
            button(menu, slots[i - start], material, "&f" + name, lore, p -> {
                if (menu.rightClick) removeItem(p, materialName, page);
                else prompt(p, "price:" + materialName, "Type buy and sell prices separated by a space. Example: 100 25");
            });
        }
        button(menu, 45, Material.ARROW, "&7Back", this::openMain);
        if (page > 0) button(menu, 48, Material.ARROW, "&ePrevious", p -> openItems(p, page - 1));
        if (start + slots.length < rows.size()) button(menu, 50, Material.ARROW, "&eNext", p -> openItems(p, page + 1));
        button(menu, 49, Material.HOPPER, "&aAdd item from hand", p -> {
            Material held = p.getInventory().getItemInMainHand().getType();
            if (held.isAir()) { p.sendMessage(color("&cHold an item first.")); return; }
            prompt(p, "add-item:" + held.name(), "Type buy sell category. Example: 100 25 Materials");
        });
        button(menu, 53, Material.BARRIER, "&cClose", Player::closeInventory);
        player.openInventory(menu.inventory);
    }

    private void removeItem(Player player, String material, int page) {
        List<Map<String,Object>> rows = copyRows();
        boolean removed = rows.removeIf(row -> material.equalsIgnoreCase(String.valueOf(row.get("material"))));
        if (!removed) { player.sendMessage(color("&cItem not found.")); return; }
        plugin.getConfig().set("shop.items", rows); saveConfig(player, "&aRemoved " + material); openItems(player, page);
    }

    private void openToggles(Player player) {
        Menu menu = create("&b&lSystem Toggles", 54);
        toggle(menu, 10, "bounty.enabled", "Bounties"); toggle(menu, 12, "shop.buy-left-click", "Shop Buying");
        toggle(menu, 14, "shop.sell-right-click", "Shop Selling"); toggle(menu, 16, "scoreboard.enabled", "Scoreboard");
        toggle(menu, 19, "teams.enabled", "Teams"); toggle(menu, 21, "shards.enabled", "Shards");
        toggle(menu, 23, "afk.enabled", "AFK"); toggle(menu, 25, "rtp.enabled", "RTP");
        toggle(menu, 28, "homes.enabled", "Homes"); toggle(menu, 30, "tpa.enabled", "TPA");
        toggle(menu, 32, "placeholders.enabled", "Placeholders"); toggle(menu, 34, "clearlag.enabled", "Clear Lag");
        button(menu, 45, Material.ARROW, "&7Back", this::openMain);
        button(menu, 49, Material.PAPER, "&eReload config", p -> { plugin.reloadConfig(); p.sendMessage(color("&aConfig reloaded.")); openToggles(p); });
        button(menu, 53, Material.BARRIER, "&cClose", Player::closeInventory); player.openInventory(menu.inventory);
    }

    private void toggle(Menu menu, int slot, String path, String label) {
        boolean active = plugin.getConfig().getBoolean(path, true);
        button(menu, slot, active ? Material.LIME_DYE : Material.GRAY_DYE, "&f" + label + ": " + (active ? "&aON" : "&cOFF"), p -> {
            plugin.getConfig().set(path, !active); saveConfig(p, "&aUpdated " + label); openToggles(p);
        });
    }

    private void openPlayers(Player player, int page) {
        Menu menu = create("&d&lPermission Players", 54);
        List<OfflinePlayer> players = new ArrayList<>(Arrays.asList(Bukkit.getOfflinePlayers()));
        players.sort(Comparator.comparing(o -> Optional.ofNullable(o.getName()).orElse("Unknown"), String.CASE_INSENSITIVE_ORDER));
        int[] slots = contentSlots(); int start = page * slots.length;
        for (int i = start; i < Math.min(players.size(), start + slots.length); i++) {
            OfflinePlayer target = players.get(i); if (target.getName() == null) continue;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD); SkullMeta meta = (SkullMeta) head.getItemMeta(); meta.setOwningPlayer(target); meta.setDisplayName(color("&e" + target.getName())); head.setItemMeta(meta);
            button(menu, slots[i - start], head, p -> openPermissions(p, target));
        }
        button(menu, 45, Material.ARROW, "&7Back", this::openMain);
        if (page > 0) button(menu, 48, Material.ARROW, "&ePrevious", p -> openPlayers(p, page - 1));
        if (start + slots.length < players.size()) button(menu, 50, Material.ARROW, "&eNext", p -> openPlayers(p, page + 1));
        button(menu, 53, Material.BARRIER, "&cClose", Player::closeInventory); player.openInventory(menu.inventory);
    }

    private void openPermissions(Player viewer, OfflinePlayer target) {
        Menu menu = create("&dPermissions: " + target.getName(), 54); int[] slots = contentSlots();
        for (int i = 0; i < PERMISSIONS.size(); i++) {
            String node = PERMISSIONS.get(i); boolean granted = plugin.getSystemData().getBoolean("user-permissions." + target.getUniqueId() + "." + node, false);
            button(menu, slots[i], granted ? Material.LIME_DYE : Material.GRAY_DYE, (granted ? "&a" : "&c") + node, p -> {
                plugin.getSystemData().set("user-permissions." + target.getUniqueId() + "." + node, !granted);
                saveSystems(); applyPermissions(target.getUniqueId()); openPermissions(p, target);
            });
        }
        button(menu, 45, Material.ARROW, "&7Back", p -> openPlayers(p, 0)); button(menu, 53, Material.BARRIER, "&cClose", Player::closeInventory); viewer.openInventory(menu.inventory);
    }

    private void prompt(Player player, String action, String message) { prompts.put(player.getUniqueId(), action); player.closeInventory(); player.sendMessage(color("&e" + message)); }
    @EventHandler public void onChat(AsyncPlayerChatEvent event) {
        String action = prompts.remove(event.getPlayer().getUniqueId()); if (action == null) return;
        event.setCancelled(true); String input = event.getMessage(); Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> handlePrompt(player, action, input));
    }
    private void handlePrompt(Player player, String action, String input) {
        if (input.equalsIgnoreCase("cancel")) { openMain(player); return; }
        if (action.equals("add-category")) {
            String category = safeName(input); List<String> categories = categories();
            if (category == null || contains(categories, category)) { player.sendMessage(color("&cInvalid or duplicate category.")); openCategories(player); return; }
            categories.add(category); plugin.getConfig().set("shop.categories", categories); saveConfig(player, "&aCategory added."); openCategories(player); return;
        }
        if (action.startsWith("rename:")) {
            String old = action.substring(7), next = safeName(input); List<String> categories = categories();
            if (next == null || contains(categories, next)) { player.sendMessage(color("&cInvalid or duplicate name.")); openCategories(player); return; }
            List<Map<String,Object>> rows=copyRows(); for(Map<String,Object> row:rows)if(old.equalsIgnoreCase(String.valueOf(row.get("category"))))row.put("category",next);
            plugin.getConfig().set("shop.items",rows); categories.removeIf(c->c.equalsIgnoreCase(old));categories.add(next);plugin.getConfig().set("shop.categories",categories);saveConfig(player,"&aCategory renamed.");openCategories(player);return;
        }
        if (action.startsWith("price:")) {
            String material=action.substring(6);String[] values=input.trim().split("\\s+");if(values.length!=2){player.sendMessage(color("&cEnter buy sell."));return;}
            Double buy=number(values[0]),sell=number(values[1]);List<Map<String,Object>>rows=copyRows();Map<String,Object> row=find(rows,material);
            if(buy==null||sell==null||row==null){player.sendMessage(color("&cInvalid price or item."));return;}row.put("buy",buy);row.put("sell",sell);plugin.getConfig().set("shop.items",rows);saveConfig(player,"&aPrices updated.");openItems(player,0);return;
        }
        if (action.startsWith("add-item:")) {
            String material=action.substring(9);String[] values=input.trim().split("\\s+",3);if(values.length<2){player.sendMessage(color("&cEnter buy sell [category]."));return;}
            Double buy=number(values[0]),sell=number(values[1]);if(buy==null||sell==null){player.sendMessage(color("&cInvalid prices."));return;}
            String category=values.length==3?values[2]:"General";if(!contains(categories(),category)){player.sendMessage(color("&cCreate category first."));return;}
            List<Map<String,Object>>rows=copyRows();Map<String,Object>row=new LinkedHashMap<>();row.put("material",material);row.put("category",category);row.put("name","&f"+pretty(material));row.put("buy",buy);row.put("sell",sell);row.put("amount",1);rows.add(row);plugin.getConfig().set("shop.items",rows);saveConfig(player,"&aItem added.");openItems(player,0);
        }
    }

    private List<String> categories(){List<String> result=new ArrayList<>(plugin.getConfig().getStringList("shop.categories"));for(Map<?,?> row:plugin.getConfig().getMapList("shop.items")){String c=text(row,"category","General");if(!contains(result,c))result.add(c);}if(!contains(result,"General"))result.add("General");return result;}
    private List<Map<String,Object>> copyRows(){List<Map<String,Object>> result=new ArrayList<>();for(Map<?,?> row:plugin.getConfig().getMapList("shop.items")){Map<String,Object> copy=new LinkedHashMap<>();row.forEach((k,v)->copy.put(String.valueOf(k),v));result.add(copy);}return result;}
    private Map<String,Object> find(List<Map<String,Object>>rows,String name){for(Map<String,Object> row:rows)if(name.equalsIgnoreCase(text(row,"material","")))return row;return null;}
    private String text(Map<?,?>row,String key,String fallback){Object value=row.get(key);return value==null?fallback:String.valueOf(value);}
    private boolean contains(List<String> list,String value){return list.stream().anyMatch(x->x.equalsIgnoreCase(value));}
    private String safeName(String value){String name=value.trim();return name.matches("[A-Za-z0-9 _-]{1,24}")?name:null;}
    private Double number(String value){try{double n=Double.parseDouble(value);return Double.isFinite(n)&&n>=0?n:null;}catch(NumberFormatException e){return null;}}
    private Material parseMaterial(String name){try{return Material.valueOf(name.toUpperCase(Locale.ROOT));}catch(IllegalArgumentException ex){return null;}}
    private String pretty(String value){StringJoiner out=new StringJoiner(" ");for(String s:value.toLowerCase(Locale.ROOT).split("_"))if(!s.isEmpty())out.add(Character.toUpperCase(s.charAt(0))+s.substring(1));return out.toString();}
    private void applyPermissions(UUID id){Player player=Bukkit.getPlayer(id);if(player==null)return;PermissionAttachment old=attachments.remove(id);if(old!=null)player.removeAttachment(old);PermissionAttachment next=player.addAttachment(plugin);for(String node:PERMISSIONS)next.setPermission(node,plugin.getSystemData().getBoolean("user-permissions."+id+"."+node,false));attachments.put(id,next);player.recalculatePermissions();}
    @EventHandler public void onJoin(PlayerJoinEvent event){applyPermissions(event.getPlayer().getUniqueId());}
    @EventHandler public void onClick(InventoryClickEvent event){if(!(event.getView().getTopInventory().getHolder() instanceof Menu menu))return;event.setCancelled(true);if(event.getClickedInventory()!=event.getView().getTopInventory()||!(event.getWhoClicked() instanceof Player p))return;menu.rightClick=event.isRightClick();Consumer<Player> action=menu.actions.get(event.getRawSlot());if(action!=null)action.accept(p);}
    @EventHandler public void onDrag(InventoryDragEvent event){if(event.getView().getTopInventory().getHolder() instanceof Menu)event.setCancelled(true);}
    private void saveConfig(Player p,String message){plugin.saveConfig();p.sendMessage(color(message));}
    private void saveSystems(){try{plugin.getSystemData().save(new File(plugin.getDataFolder(),"systems.yml"));}catch(IOException ex){plugin.getLogger().warning("Could not save systems.yml: "+ex.getMessage());}}
    private Menu create(String title,int size){Menu m=new Menu();m.inventory=Bukkit.createInventory(m,size,color(TITLE+" &8| "+title));return m;}
    private void button(Menu menu,int slot,Material material,String name,Consumer<Player> action){button(menu,slot,item(material,name),action);}
    private void button(Menu menu,int slot,Material material,String name,String lore,Consumer<Player> action){button(menu,slot,item(material,name,lore),action);}
    private void button(Menu menu,int slot,Material material,String name,String lore1,String lore2,Consumer<Player> action){button(menu,slot,item(material,name,lore1,lore2),action);}
    private void button(Menu menu,int slot,Material material,String name,String lore1,String lore2,String lore3,Consumer<Player> action){button(menu,slot,item(material,name,lore1,lore2,lore3),action);}
    private void button(Menu menu,int slot,Material material,String name,String lore1,String lore2,String lore3,String lore4,Consumer<Player> action){button(menu,slot,item(material,name,lore1,lore2,lore3,lore4),action);}
    private void button(Menu menu,int slot,ItemStack item,Consumer<Player> action){menu.inventory.setItem(slot,item);menu.actions.put(slot,action);}
    private void fill(Menu menu,Material material){ItemStack pane=item(material," ");for(int i=0;i<menu.inventory.getSize();i++)menu.inventory.setItem(i,pane);}
    private ItemStack item(Material material,String name,String...lore){ItemStack stack=new ItemStack(material);ItemMeta meta=stack.getItemMeta();meta.setDisplayName(color(name));if(lore.length>0)meta.setLore(Arrays.stream(lore).map(this::color).toList());stack.setItemMeta(meta);return stack;}
    private int[] contentSlots(){return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43};}
    private String color(String text){return org.bukkit.ChatColor.translateAlternateColorCodes('&',text==null?"":text);}
    private static final class Menu implements InventoryHolder{Inventory inventory;boolean rightClick;final Map<Integer,Consumer<Player>>actions=new HashMap<>();public Inventory getInventory(){return inventory;}}
}
