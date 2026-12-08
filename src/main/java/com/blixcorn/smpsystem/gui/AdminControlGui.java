package com.blixcorn.smpsystem.gui;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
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

/** Admin GUI for shop categories, shop entries, feature switches, and safe player permissions. */
public final class AdminControlGui implements Listener, CommandExecutor {
    private static final String TITLE = "§8§lBLIXCORN §7» §cAdmin Control";
    private static final List<String> SAFE_PERMISSIONS = List.of(
            "blixcorn.feed", "blixcorn.heal", "blixcorn.fly", "blixcorn.repair",
            "blixcorn.shop.admin", "blixcorn.economy.admin", "blixcorn.shards.admin",
            "blixcorn.keyall", "blixcorn.clearlag", "blixcorn.statswipe", "blixcorn.amethyst",
            "blixcorn.admin"
    );
    private final BlixCornSMP plugin;
    private final Map<UUID, String> chatPrompts = new HashMap<>();
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    public AdminControlGui(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(color("&cPlayers only.")); return true; }
        if (!player.hasPermission("blixcorn.admin.gui") && !player.isOp()) { player.sendMessage(color("&cYou do not have permission.")); return true; }
        openMain(player);
        return true;
    }

    private void openMain(Player p) {
        Menu menu = menu("&8&lADMIN CONTROL PANEL", 54, "main", null);
        fill(menu, Material.BLACK_STAINED_GLASS_PANE);
        button(menu, 10, Material.EMERALD, "&a&lShop Items", "&7Add, remove and edit prices", "&eClick to open", x -> openItems(x, 0));
        button(menu, 12, Material.BARREL, "&6&lShop Categories", "&7Create, rename or delete categories", "&eClick to open", this::openCategories);
        button(menu, 14, Material.COMPARATOR, "&b&lSystem Controls", "&7Enable or disable available modules", "&eClick to open", this::openSystems);
        button(menu, 16, Material.NAME_TAG, "&d&lPlayer Permissions", "&7Grant or revoke safe plugin permissions", "&eClick to open", x -> openPermissionPlayers(x, 0));
        button(menu, 49, Material.BARRIER, "&cClose", "", x -> x.closeInventory());
        p.openInventory(menu.inventory);
    }

    private void openCategories(Player p) {
        Menu menu = menu("&8&lSHOP CATEGORIES", 54, "categories", null); fill(menu, Material.GRAY_STAINED_GLASS_PANE);
        List<String> categories = categories(); int slot = 10;
        for (String category : categories) {
            if (slot % 9 == 8) slot += 2;
            if (slot >= 44) break;
            long count = plugin.getConfig().getMapList("shop.items").stream().filter(row -> category.equalsIgnoreCase(String.valueOf(row.get("category")))).count();
            button(menu, slot++, Material.CHEST, "&e" + category, "&7Items: &f" + count, "&cRight-click: delete category", x -> {
                if (menu.clickRight) deleteCategory(x, category); else prompt(x, "category-rename:" + category, "Enter the new category name in chat.");
            });
        }
        button(menu, 45, Material.ARROW, "&7Back", "", this::openMain);
        button(menu, 49, Material.LIME_DYE, "&aAdd Category", "&7Click, then type its name in chat", x -> prompt(x, "category-add", "Enter a category name in chat."));
        button(menu, 53, Material.BARRIER, "&cClose", "", Player::closeInventory);
        p.openInventory(menu.inventory);
    }

    private void deleteCategory(Player p, String category) {
        if (category.equalsIgnoreCase("General")) { p.sendMessage(color("&cThe General category cannot be deleted.")); return; }
        List<Map<?, ?>> old = plugin.getConfig().getMapList("shop.items"); List<Map<String, Object>> next = new ArrayList<>();
        for (Map<?, ?> row : old) {
            Map<String, Object> copy = copy(row);
            if (category.equalsIgnoreCase(String.valueOf(copy.get("category")))) copy.put("category", "General");
            next.add(copy);
        }
        plugin.getConfig().set("shop.items", next);
        List<String> cats = categories(); cats.removeIf(c -> c.equalsIgnoreCase(category)); plugin.getConfig().set("shop.categories", cats);
        saveConfig(p, "&aDeleted category &e" + category + "&a. Its items were moved to General."); openCategories(p);
    }

    private void openItems(Player p, int page) {
        Menu menu = menu("&8&lSHOP ITEMS &7| Page " + (page + 1), 54, "items", null); fill(menu, Material.GRAY_STAINED_GLASS_PANE);
        List<Map<?, ?>> rows = plugin.getConfig().getMapList("shop.items");
        int[] slots = contentSlots();
        for (int i = page * slots.length; i < Math.min(rows.size(), (page + 1) * slots.length); i++) {
            Map<?, ?> row = rows.get(i); int index = i; Material material = parseMaterial(String.valueOf(row.get("material")));
            if (material == null) continue;
            String mat = material.name(); String cat = String.valueOf(row.getOrDefault("category", "General"));
            button(menu, slots[i - page * slots.length], material, "&f" + row.getOrDefault("name", pretty(mat)), "&7Category: &e" + cat,
                    "&aBuy: &f" + row.getOrDefault("buy", 0), "&cSell: &f" + row.getOrDefault("sell", 0), "&7Left: edit prices | Right: remove",
                    x -> { if (menu.clickRight) removeItem(x, mat, page); else prompt(x, "item-price:" + mat, "Enter: buy sell (example: 125 35)"); });
        }
        button(menu, 45, Material.ARROW, "&7Back", "", this::openMain);
        if (page > 0) button(menu, 48, Material.ARROW, "&ePrevious page", "", x -> openItems(x, page - 1));
        if ((page + 1) * slots.length < rows.size()) button(menu, 50, Material.ARROW, "&eNext page", "", x -> openItems(x, page + 1));
        button(menu, 49, Material.HOPPER, "&aAdd item from hand", "&7Hold an item in your main hand", "&eClick to set price in chat", x -> addItemFromHand(x));
        button(menu, 53, Material.BARRIER, "&cClose", "", Player::closeInventory);
        p.openInventory(menu.inventory);
    }

    private void addItemFromHand(Player p) {
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getType().isAir()) { p.sendMessage(color("&cHold the item you want to add.")); return; }
        Material mat = held.getType();
        if (findItem(mat.name()) != null) { p.sendMessage(color("&cThat item is already in the shop.")); return; }
        prompt(p, "item-add:" + mat.name(), "Enter: buy sell category (example: 100 25 Materials)");
    }

    private void removeItem(Player p, String material, int page) {
        List<Map<String, Object>> rows = copyRows();
        rows.removeIf(row -> material.equalsIgnoreCase(String.valueOf(row.get("material"))));
        plugin.getConfig().set("shop.items", rows); saveConfig(p, "&aRemoved &f" + material + " &afrom the shop."); openItems(p, page);
    }

    private void openSystems(Player p) {
        Menu menu = menu("&8&lSYSTEM CONTROLS", 54, "systems", null); fill(menu, Material.BLACK_STAINED_GLASS_PANE);
        toggle(menu, 10, "bounty.enabled", Material.DIAMOND_SWORD, "Bounty System");
        toggle(menu, 12, "shop.buy-left-click", Material.EMERALD, "Shop Buying");
        toggle(menu, 14, "shop.sell-right-click", Material.GOLD_INGOT, "Shop Selling");
        toggle(menu, 16, "scoreboard.enabled", Material.BOOK, "Scoreboard / Tablist");
        toggle(menu, 19, "teams.enabled", Material.WHITE_BANNER, "Teams");
        toggle(menu, 21, "shards.enabled", Material.AMETHYST_SHARD, "Shards");
        toggle(menu, 23, "afk.enabled", Material.CLOCK, "AFK System");
        toggle(menu, 25, "rtp.enabled", Material.ENDER_PEARL, "Random Teleport");
        toggle(menu, 28, "homes.enabled", Material.RED_BED, "Homes");
        toggle(menu, 30, "tpa.enabled", Material.ENDER_EYE, "TPA Requests");
        toggle(menu, 32, "placeholders.enabled", Material.NAME_TAG, "PlaceholderAPI Expansion");
        toggle(menu, 34, "clearlag.enabled", Material.HOPPER, "Clear Lag");
        button(menu, 45, Material.ARROW, "&7Back", "", this::openMain);
        button(menu, 49, Material.PAPER, "&eReload config", "&7Reload settings from config.yml", x -> { plugin.reloadConfig(); x.sendMessage(color("&aConfiguration reloaded.")); openSystems(x); });
        button(menu, 53, Material.BARRIER, "&cClose", "", Player::closeInventory);
        p.openInventory(menu.inventory);
    }

    private void toggle(Menu menu, int slot, String path, Material icon, String label) {
        boolean enabled = plugin.getConfig().getBoolean(path, true);
        button(menu, slot, enabled ? Material.LIME_DYE : Material.GRAY_DYE, "&f" + label + ": " + (enabled ? "&aON" : "&cOFF"), "&7Click to toggle", p -> {
            plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, true)); saveConfig(p, "&aUpdated " + label + " setting."); openSystems(p);
        });
    }

    private void openPermissionPlayers(Player p, int page) {
        Menu menu = menu("&8&lPERMISSIONS &7| Choose player", 54, "perm-players", null); fill(menu, Material.GRAY_STAINED_GLASS_PANE);
        List<OfflinePlayer> players = new ArrayList<>(Arrays.asList(Bukkit.getOfflinePlayers()));
        players.sort(Comparator.comparing(o -> Optional.ofNullable(o.getName()).orElse("Unknown"), String.CASE_INSENSITIVE_ORDER));
        int[] slots = contentSlots();
        for (int i = page * slots.length; i < Math.min(players.size(), (page + 1) * slots.length); i++) {
            OfflinePlayer target = players.get(i); if (target.getName() == null) continue;
            ItemStack head = new ItemStack(Material.PLAYER_HEAD); SkullMeta meta = (SkullMeta) head.getItemMeta(); meta.setOwningPlayer(target); meta.setDisplayName(color("&e" + target.getName())); head.setItemMeta(meta);
            button(menu, slots[i - page * slots.length], head, "&7Click to manage plugin permissions", x -> openPlayerPermissions(x, target));
        }
        button(menu, 45, Material.ARROW, "&7Back", "", this::openMain);
        if (page > 0) button(menu, 48, Material.ARROW, "&ePrevious", "", x -> openPermissionPlayers(x, page - 1));
        if ((page + 1) * slots.length < players.size()) button(menu, 50, Material.ARROW, "&eNext", "", x -> openPermissionPlayers(x, page + 1));
        button(menu, 53, Material.BARRIER, "&cClose", "", Player::closeInventory); p.openInventory(menu.inventory);
    }

    private void openPlayerPermissions(Player viewer, OfflinePlayer target) {
        Menu menu = menu("&8&lPERMISSIONS &7| " + target.getName(), 54, "permissions", null); fill(menu, Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < SAFE_PERMISSIONS.size(); i++) {
            String node = SAFE_PERMISSIONS.get(i); boolean granted = hasStoredPermission(target.getUniqueId(), node);
            final int slot = contentSlots()[i];
            button(menu, slot, granted ? Material.LIME_DYE : Material.GRAY_DYE, (granted ? "&a" : "&c") + node,
                    "&7Click to " + (granted ? "revoke" : "grant"), x -> {
                        String path = "user-permissions." + target.getUniqueId() + "." + node;
                        plugin.getSystemData().set(path, !granted); saveSystems(); applyPermissions(target.getUniqueId()); openPlayerPermissions(x, target);
                    });
        }
        button(menu, 45, Material.ARROW, "&7Back", "", x -> openPermissionPlayers(x, 0));
        button(menu, 49, Material.PAPER, "&ePermission list", "&7Only safe BlixCorn nodes are managed here.", "&cAdmin access is powerful.");
        button(menu, 53, Material.BARRIER, "&cClose", "", Player::closeInventory); viewer.openInventory(menu.inventory);
    }

    private void prompt(Player p, String action, String message) {
        chatPrompts.put(p.getUniqueId(), action); p.closeInventory(); p.sendMessage(color("&e" + message)); p.sendMessage(color("&7Type &ccancel &7to abort."));
    }

    @EventHandler public void onChat(AsyncPlayerChatEvent event) {
        String action = chatPrompts.remove(event.getPlayer().getUniqueId()); if (action == null) return;
        event.setCancelled(true); String input = event.getMessage(); Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> handlePrompt(player, action, input));
    }

    private void handlePrompt(Player p, String action, String input) {
        if (input.equalsIgnoreCase("cancel")) { p.sendMessage(color("&cCancelled.")); openMain(p); return; }
        if (action.equals("category-add")) {
            String name = safeName(input); if (name == null) { p.sendMessage(color("&cInvalid category name.")); openCategories(p); return; }
            List<String> categories = categories(); if (containsIgnoreCase(categories, name)) { p.sendMessage(color("&cThat category already exists.")); openCategories(p); return; }
            categories.add(name); plugin.getConfig().set("shop.categories", categories); saveConfig(p, "&aCategory created: &e" + name); openCategories(p); return;
        }
        if (action.startsWith("category-rename:")) {
            String old = action.substring("category-rename:".length()), name = safeName(input);
            if (name == null || containsIgnoreCase(categories(), name)) { p.sendMessage(color("&cInvalid or duplicate category.")); openCategories(p); return; }
            for (Map<String, Object> row : copyRows()) if (old.equalsIgnoreCase(String.valueOf(row.get("category")))) row.put("category", name);
            plugin.getConfig().set("shop.items", copyRowsRenamed(old, name));
            List<String> categories = categories(); categories.removeIf(c -> c.equalsIgnoreCase(old)); categories.add(name); plugin.getConfig().set("shop.categories", categories);
            saveConfig(p, "&aRenamed category to &e" + name); openCategories(p); return;
        }
        if (action.startsWith("item-price:")) {
            String material = action.substring("item-price:".length()); String[] parts = input.trim().split("\\s+");
            if (parts.length != 2) { p.sendMessage(color("&cEnter two prices: buy sell.")); openItems(p, 0); return; }
            Double buy = number(parts[0]), sell = number(parts[1]); Map<String, Object> row = findItem(material);
            if (buy == null || sell == null || row == null) { p.sendMessage(color("&cInvalid prices or item.")); openItems(p, 0); return; }
            row.put("buy", buy); row.put("sell", sell); saveShopRows(); saveConfig(p, "&aPrices updated for &f" + material); openItems(p, 0); return;
        }
        if (action.startsWith("item-add:")) {
            String material = action.substring("item-add:".length()); String[] parts = input.trim().split("\\s+", 3);
            if (parts.length < 2) { p.sendMessage(color("&cEnter: buy sell [category].")); openItems(p, 0); return; }
            Double buy = number(parts[0]), sell = number(parts[1]); if (buy == null || sell == null) { p.sendMessage(color("&cPrices must be non-negative numbers.")); openItems(p, 0); return; }
            Material mat = parseMaterial(material); if (mat == null) { openItems(p, 0); return; }
            String category = parts.length == 3 ? parts[2] : "General"; if (!containsIgnoreCase(categories(), category)) { p.sendMessage(color("&cCreate that category first.")); openItems(p, 0); return; }
            List<Map<String, Object>> rows = copyRows(); Map<String, Object> row = new LinkedHashMap<>(); row.put("material", material); row.put("category", category); row.put("name", "&f" + pretty(material)); row.put("buy", buy); row.put("sell", sell); row.put("amount", 1); rows.add(row);
            plugin.getConfig().set("shop.items", rows); saveConfig(p, "&aAdded &f" + material + " &ato the shop."); openItems(p, 0);
        }
    }

    private List<Map<String, Object>> copyRowsRenamed(String oldName, String newName) {
        List<Map<String, Object>> rows = copyRows(); for (Map<String, Object> row : rows) if (oldName.equalsIgnoreCase(String.valueOf(row.get("category")))) row.put("category", newName); return rows;
    }
    private void saveShopRows() { plugin.getConfig().set("shop.items", copyRows()); }
    private List<Map<String, Object>> copyRows() { List<Map<String, Object>> result = new ArrayList<>(); for (Map<?, ?> row : plugin.getConfig().getMapList("shop.items")) result.add(copy(row)); return result; }
    private Map<String, Object> copy(Map<?, ?> row) { Map<String, Object> result = new LinkedHashMap<>(); row.forEach((k, v) -> result.put(String.valueOf(k), v)); return result; }
    private Map<String, Object> findItem(String material) { for (Map<String, Object> row : copyRows()) if (material.equalsIgnoreCase(String.valueOf(row.get("material")))) return row; return null; }
    private List<String> categories() {
        List<String> result = new ArrayList<>(plugin.getConfig().getStringList("shop.categories"));
        for (Map<?, ?> row : plugin.getConfig().getMapList("shop.items")) { String category = String.valueOf(row.getOrDefault("category", "General")); if (!containsIgnoreCase(result, category)) result.add(category); }
        if (!containsIgnoreCase(result, "General")) result.add("General"); return result;
    }
    private boolean containsIgnoreCase(List<String> values, String search) { return values.stream().anyMatch(value -> value.equalsIgnoreCase(search)); }
    private String safeName(String input) { String value = input.trim(); return value.matches("[A-Za-z0-9 _-]{1,24}") ? value : null; }
    private Double number(String value) { try { double n = Double.parseDouble(value); return Double.isFinite(n) && n >= 0 ? n : null; } catch (NumberFormatException e) { return null; } }
    private Material parseMaterial(String s) { try { return Material.valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException ex) { return null; } }
    private boolean hasStoredPermission(UUID id, String node) { return plugin.getSystemData().getBoolean("user-permissions." + id + "." + node, false); }
    private void applyPermissions(UUID id) {
        Player target = Bukkit.getPlayer(id); if (target == null) return;
        PermissionAttachment old = attachments.remove(id); if (old != null) target.removeAttachment(old);
        PermissionAttachment attachment = target.addAttachment(plugin); attachments.put(id, attachment);
        for (String node : SAFE_PERMISSIONS) if (hasStoredPermission(id, node)) attachment.setPermission(node, true);
        target.recalculatePermissions();
    }
    @EventHandler public void onJoin(PlayerJoinEvent event) { applyPermissions(event.getPlayer().getUniqueId()); }
    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) return;
        event.setCancelled(true); if (event.getClickedInventory() != event.getView().getTopInventory() || !(event.getWhoClicked() instanceof Player p)) return;
        menu.clickRight = event.isRightClick(); Runnable action = menu.actions.get(event.getRawSlot()); if (action != null) action.run();
    }
    @EventHandler public void onDrag(InventoryDragEvent event) { if (event.getView().getTopInventory().getHolder() instanceof Menu) event.setCancelled(true); }
    private void saveConfig(Player p, String message) { try { plugin.saveConfig(); p.sendMessage(color(message)); } catch (Exception ex) { p.sendMessage(color("&cCould not save config.yml: " + ex.getMessage())); } }
    private void saveSystems() { try { plugin.getSystemData().save(new File(plugin.getDataFolder(), "systems.yml")); } catch (IOException ex) { plugin.getLogger().warning("Could not save permissions: " + ex.getMessage()); } }
    private Menu menu(String title, int size, String type, Object data) { Menu menu = new Menu(type, data); menu.inventory = Bukkit.createInventory(menu, size, color(TITLE + " &8| " + title)); return menu; }
    private void fill(Menu menu, Material material) { ItemStack pane = item(material, " "); for (int i=0;i<menu.inventory.getSize();i++) menu.inventory.setItem(i,pane); }
    private void button(Menu menu, int slot, Material material, String name, String lore, java.util.function.Consumer<Player> action) { button(menu, slot, material, name, new String[]{lore}, action); }
    private void button(Menu menu, int slot, Material material, String name, String lore1, String lore2, java.util.function.Consumer<Player> action) { button(menu, slot, material, name, new String[]{lore1,lore2}, action); }
    private void button(Menu menu, int slot, Material material, String name, String lore1, String lore2, String lore3, java.util.function.Consumer<Player> action) { button(menu, slot, material, name, new String[]{lore1,lore2,lore3}, action); }
    private void button(Menu menu, int slot, Material material, String name, String lore1, String lore2, String lore3, String lore4, java.util.function.Consumer<Player> action) { button(menu, slot, material, name, new String[]{lore1,lore2,lore3,lore4}, action); }
    private void button(Menu menu, int slot, ItemStack stack, String lore, java.util.function.Consumer<Player> action) { ItemMeta meta = stack.getItemMeta(); meta.setLore(List.of(color(lore))); stack.setItemMeta(meta); menu.inventory.setItem(slot, stack); menu.actions.put(slot, () -> action.accept((Player) menu.viewer)); }
    private void button(Menu menu, int slot, Material material, String name, String[] lore, java.util.function.Consumer<Player> action) { menu.inventory.setItem(slot, item(material, name, lore)); menu.actions.put(slot, () -> action.accept((Player) menu.viewer)); }
    private ItemStack item(Material material, String name, String... lore) { ItemStack stack = new ItemStack(material); ItemMeta meta=stack.getItemMeta(); meta.setDisplayName(color(name)); if(lore.length>0) meta.setLore(Arrays.stream(lore).map(this::color).toList()); stack.setItemMeta(meta); return stack; }
    private int[] contentSlots() { return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43}; }
    private String pretty(String raw) { StringJoiner j=new StringJoiner(" "); for(String s:raw.toLowerCase(Locale.ROOT).split("_")) if(!s.isEmpty()) j.add(Character.toUpperCase(s.charAt(0))+s.substring(1)); return j.toString(); }
    private String color(String s) { return org.bukkit.ChatColor.translateAlternateColorCodes('&', s == null ? "" : s); }

    private static final class Menu implements InventoryHolder {
        final String type; final Object data; final Map<Integer,Runnable> actions=new HashMap<>(); Inventory inventory; boolean clickRight; Object viewer;
        Menu(String type,Object data){this.type=type;this.data=data;}
        @Override public Inventory getInventory(){return inventory;}
    }
}
