package com.blixcorn.smpsystem.gui;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.io.File;
import java.util.*;
import java.util.function.Consumer;

/** Interactive, paginated menus for the main SMP systems. */
public final class GuiManager implements Listener, CommandExecutor {
    private static final String PREFIX = "&8&lBLIXCORN &7» ";
    private final BlixCornSMP plugin;

    public GuiManager(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) { sender.sendMessage(plugin.message("&cهذا الأمر للاعبين فقط.")); return true; }
        openMain(player);
        return true;
    }

    private void openMain(Player player) {
        MenuHolder holder = menu("&8✦ &6BlixCorn &8| &fالقائمة الرئيسية", 54, "main", 0);
        fill(holder, Material.BLACK_STAINED_GLASS_PANE, " ");
        add(holder, 10, item(Material.COMPASS, "&b&lالبيوت", "&7استعرض بيوتك المحفوظة", "&eاضغط للفتح"), p -> openHomes(p, 0));
        add(holder, 12, item(Material.MAP, "&a&lالوارب", "&7استكشف نقاط الانتقال", "&eاضغط للفتح"), p -> openWarps(p, 0));
        add(holder, 14, item(Material.EMERALD, "&6&lالمتجر", "&7اشترِ وبِع أغراضك", "&eاضغط للفتح"), p -> p.performCommand("shop"));
        add(holder, 16, item(Material.ENDER_PEARL, "&d&lاللاعبون", "&7اطلب انتقالاً للاعب متصل", "&eاضغط للفتح"), p -> openPlayers(p, 0));
        add(holder, 29, item(Material.GOLD_INGOT, "&e&lالمحفظة", "&7رصيدك: &f" + plugin.formatMoney(plugin.getBalance(player)), "&7لإرسال المال استخدم &f/pay"), p -> p.performCommand("balance"));
        add(holder, 31, playerHead(player, "&b&lملفي الشخصي", "&7اسمك: &f" + player.getName(), "&7مستوى الخبرة: &f" + player.getLevel(), "&7وقت اللعب: &f" + formatTicks(player.getStatistic(Statistic.PLAY_ONE_MINUTE))), p -> openProfile(p));
        add(holder, 33, item(Material.CRAFTING_TABLE, "&a&lأدوات سريعة", "&7صندوق النهاية، التصنيع، العدة", "&eاضغط للفتح"), p -> openUtilities(p));
        add(holder, 49, item(Material.BARRIER, "&cإغلاق", "&7إغلاق هذه القائمة"), Player::closeInventory);
        player.openInventory(holder.inventory);
    }

    private void openHomes(Player player, int page) {
        List<Map.Entry<String, org.bukkit.Location>> homes = new ArrayList<>(plugin.getHomes(player.getUniqueId()).entrySet());
        MenuHolder holder = menu("&8✦ &6بيوتك &8| &7صفحة " + (page + 1), 54, "homes", page);
        fill(holder, Material.GRAY_STAINED_GLASS_PANE, " ");
        int start = page * 45;
        for (int i = start; i < Math.min(start + 45, homes.size()); i++) {
            var home = homes.get(i);
            int slot = i - start;
            add(holder, slot, item(Material.RED_BED, "&a" + home.getKey(), "&7العالم: &f" + home.getValue().getWorld().getName(), "&eاضغط للانتقال"), p -> { p.closeInventory(); p.performCommand("home " + home.getKey()); });
        }
        navigation(holder, page, homes.size(), p -> openHomes(p, page - 1), p -> openHomes(p, page + 1));
        add(holder, 49, item(Material.OAK_SIGN, "&aحفظ بيت جديد", "&7يحفظ موقعك الحالي كـ home", "&eاضغط للحفظ"), p -> { p.closeInventory(); p.performCommand("sethome"); });
        add(holder, 45, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openWarps(Player player, int page) {
        YamlConfiguration data = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "systems.yml"));
        var section = data.getConfigurationSection("warps");
        List<String> warps = section == null ? new ArrayList<>() : new ArrayList<>(section.getKeys(false));
        Collections.sort(warps, String.CASE_INSENSITIVE_ORDER);
        MenuHolder holder = menu("&8✦ &6نقاط الانتقال &8| &7صفحة " + (page + 1), 54, "warps", page);
        fill(holder, Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = page * 45; i < Math.min((page + 1) * 45, warps.size()); i++) {
            String warp = warps.get(i); int slot = i - page * 45;
            add(holder, slot, item(Material.LODESTONE, "&b" + warp, "&7انتقال إلى هذه النقطة", "&eاضغط للانتقال"), p -> { p.closeInventory(); p.performCommand("warp " + warp); });
        }
        navigation(holder, page, warps.size(), p -> openWarps(p, page - 1), p -> openWarps(p, page + 1));
        add(holder, 45, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openPlayers(Player player, int page) {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.remove(player);
        online.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        MenuHolder holder = menu("&8✦ &dاللاعبون المتصلون &8| &7صفحة " + (page + 1), 54, "players", page);
        fill(holder, Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = page * 45; i < Math.min((page + 1) * 45, online.size()); i++) {
            Player target = online.get(i); int slot = i - page * 45;
            add(holder, slot, head(target, "&d" + target.getName(), "&7المستوى: &f" + target.getLevel(), "&eاضغط لإرسال طلب TPA"), p -> { p.closeInventory(); p.performCommand("tpa " + target.getName()); });
        }
        navigation(holder, page, online.size(), p -> openPlayers(p, page - 1), p -> openPlayers(p, page + 1));
        add(holder, 45, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openProfile(Player player) {
        MenuHolder holder = menu("&8✦ &bملف اللاعب", 27, "profile", 0);
        fill(holder, Material.BLACK_STAINED_GLASS_PANE, " ");
        add(holder, 11, playerHead(player, "&b" + player.getName(), "&7اللعب: &f" + formatTicks(player.getStatistic(Statistic.PLAY_ONE_MINUTE)), "&7الخبرة: &f" + player.getTotalExperience(), "&7الرصيد: &6" + plugin.formatMoney(plugin.getBalance(player))), p -> {});
        add(holder, 13, item(Material.EXPERIENCE_BOTTLE, "&aإحصائيات", "&7المستوى: &f" + player.getLevel(), "&7الصحة: &f" + (int) player.getHealth() + "/" + (int) player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue(), "&7الجوع: &f" + player.getFoodLevel()), p -> {});
        add(holder, 15, item(Material.GOLD_INGOT, "&6رصيدك", "&e" + plugin.formatMoney(plugin.getBalance(player)) + " coins"), p -> p.performCommand("balance"));
        add(holder, 22, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openUtilities(Player player) {
        MenuHolder holder = menu("&8✦ &aالأدوات السريعة", 45, "utilities", 0);
        fill(holder, Material.BLACK_STAINED_GLASS_PANE, " ");
        add(holder, 10, item(Material.ENDER_CHEST, "&5صندوق النهاية", "&7افتح Ender Chest"), p -> { p.closeInventory(); p.performCommand("enderchest"); });
        add(holder, 12, item(Material.CRAFTING_TABLE, "&aطاولة التصنيع", "&7افتح واجهة التصنيع"), p -> { p.closeInventory(); p.performCommand("craft"); });
        add(holder, 14, item(Material.CHEST, "&6العدة اليومية", "&7استلم عدة البداية كل 24 ساعة"), p -> { p.closeInventory(); p.performCommand("kit starter"); });
        add(holder, 16, item(Material.SUNFLOWER, "&eالمكافأة اليومية", "&7استلم مكافأتك اليومية"), p -> { p.closeInventory(); p.performCommand("daily"); });
        add(holder, 29, item(Material.COMPASS, "&bانتقال عشوائي", "&7اكتشف مكاناً جديداً"), p -> { p.closeInventory(); p.performCommand("rtp"); });
        add(holder, 31, item(Material.CLOCK, "&aالعودة للسبون", "&7ارجع إلى نقطة البداية"), p -> { p.closeInventory(); p.performCommand("spawn"); });
        add(holder, 33, item(Material.PAPER, "&fقوانين السيرفر", "&7اقرأ قوانين اللعب"), p -> { p.closeInventory(); p.performCommand("rules"); });
        add(holder, 40, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void navigation(MenuHolder holder, int page, int count, Consumer<Player> previous, Consumer<Player> next) {
        if (page > 0) add(holder, 48, item(Material.ARROW, "&eالصفحة السابقة"), previous);
        if ((page + 1) * 45 < count) add(holder, 50, item(Material.ARROW, "&eالصفحة التالية"), next);
        add(holder, 53, item(Material.BARRIER, "&cإغلاق"), Player::closeInventory);
    }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory() || !(event.getWhoClicked() instanceof Player player)) return;
        Consumer<Player> action = holder.actions.get(event.getRawSlot());
        if (action != null) action.accept(player);
    }

    @EventHandler public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }

    private MenuHolder menu(String title, int size, String type, int page) {
        MenuHolder holder = new MenuHolder(type, page);
        holder.inventory = Bukkit.createInventory(holder, size, plugin.message(PREFIX + title));
        return holder;
    }
    private void add(MenuHolder holder, int slot, ItemStack stack, Consumer<Player> action) { holder.inventory.setItem(slot, stack); holder.actions.put(slot, action); }
    private void fill(MenuHolder holder, Material material, String name) {
        ItemStack pane = item(material, name);
        for (int i = 0; i < holder.inventory.getSize(); i++) holder.inventory.setItem(i, pane);
    }
    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material); ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(plugin.message(name));
        if (lore.length > 0) meta.setLore(Arrays.stream(lore).map(plugin::message).toList());
        stack.setItemMeta(meta); return stack;
    }
    private ItemStack playerHead(Player player, String name, String... lore) { return head(player, name, lore); }
    private ItemStack head(Player player, String name, String... lore) {
        ItemStack stack = new ItemStack(Material.PLAYER_HEAD); SkullMeta meta = (SkullMeta) stack.getItemMeta();
        meta.setOwningPlayer(player); meta.setDisplayName(plugin.message(name));
        if (lore.length > 0) meta.setLore(Arrays.stream(lore).map(plugin::message).toList());
        stack.setItemMeta(meta); return stack;
    }
    private String formatTicks(int ticks) { long minutes = ticks / 20L / 60L; return (minutes / 60) + "h " + (minutes % 60) + "m"; }

    private static final class MenuHolder implements InventoryHolder {
        private final String type; private final int page; private final Map<Integer, Consumer<Player>> actions = new HashMap<>(); private Inventory inventory;
        private MenuHolder(String type, int page) { this.type = type; this.page = page; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
