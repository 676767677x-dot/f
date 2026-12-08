package com.blixcorn.smpsystem.gui;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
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

/** A polished, paginated menu hub for BlixCorn SMP. */
public final class GuiManager implements Listener, CommandExecutor {
    private static final String PREFIX = "&8&lBLIXCORN &7» ";
    private final BlixCornSMP plugin;

    public GuiManager(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(plugin.message("&cهذا الأمر للاعبين فقط."));
            return true;
        }
        openMain(player);
        return true;
    }

    public void openHomes(Player player) { openHomes(player, 0); }

    private void openMain(Player player) {
        MenuHolder holder = menu("&6&lالقائمة الرئيسية", 54, "main", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 10, item(Material.RED_BED, "&c&lالبيوت", "&7انتقل إلى بيوتك واحفظ مواقعك", "&eاضغط لفتح القائمة"), p -> openHomes(p, 0));
        add(holder, 12, item(Material.LODESTONE, "&b&lالتنقل", "&7السبون والوارب والانتقال العشوائي", "&eاضغط لفتح القائمة"), p -> openTravel(p));
        add(holder, 14, item(Material.EMERALD, "&a&lالمتجر", "&7تسوق الموارد والأغراض", "&eاضغط لفتح المتجر"), p -> run(p, "shop"));
        add(holder, 16, item(Material.ENDER_PEARL, "&d&lاللاعبون وطلبات TPA", "&7اطلب الانتقال إلى لاعب أو اطلبه إليك", "&eاضغط لفتح القائمة"), p -> openPlayers(p, 0));
        add(holder, 28, item(Material.GOLD_INGOT, "&6&lالمحفظة", "&7رصيدك الحالي: &e" + plugin.formatMoney(plugin.getBalance(player)), "&7الدفع للاعبين: &f/pay <اللاعب> <المبلغ>"), this::openEconomy);
        add(holder, 30, playerHead(player, "&b&lملفي الشخصي", "&7الاسم: &f" + player.getName(), "&7المستوى: &f" + player.getLevel(), "&7وقت اللعب: &f" + formatTicks(player.getStatistic(Statistic.PLAY_ONE_MINUTE))), this::openProfile);
        add(holder, 32, item(Material.CRAFTING_TABLE, "&a&lالأدوات والخدمات", "&7المكافآت والعدة وأدوات اللاعب", "&eاضغط لفتح القائمة"), this::openUtilities);
        add(holder, 34, item(Material.BOOK, "&e&lمعلومات السيرفر", "&7القوانين والأنظمة المتاحة", "&eاضغط لفتح القائمة"), this::openServer);
        add(holder, 49, item(Material.BARRIER, "&cإغلاق"), Player::closeInventory);
        player.openInventory(holder.inventory);
    }

    private void openHomes(Player player, int page) {
        List<Map.Entry<String, org.bukkit.Location>> homes = new ArrayList<>(plugin.getHomes(player.getUniqueId()).entrySet());
        homes.sort(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER));
        MenuHolder holder = menu("&c&lبيوتي &8• &7" + homes.size() + "/" + plugin.getConfig().getInt("max-homes", 10), 54, "homes", page);
        frame(holder, Material.GRAY_STAINED_GLASS_PANE);
        int start = page * 28;
        for (int i = start; i < Math.min(start + 28, homes.size()); i++) {
            Map.Entry<String, org.bukkit.Location> entry = homes.get(i);
            String homeName = entry.getKey();
            org.bukkit.Location location = entry.getValue();
            if (location == null || location.getWorld() == null) continue;
            int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};
            int slot = slots[i - start];
            add(holder, slot, item(Material.RED_BED, "&c&l" + homeName,
                    "&7العالم: &f" + location.getWorld().getName(),
                    "&7الإحداثيات: &f" + location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ(),
                    "", "&aكليك يسار: انتقال", "&cكليك يمين: حذف البيت"), p -> {
                if (holder.lastClick == ClickType.RIGHT || holder.lastClick == ClickType.SHIFT_RIGHT) {
                    plugin.getHomes(p.getUniqueId()).remove(homeName);
                    plugin.saveData();
                    p.sendMessage(plugin.message("&cتم حذف البيت &f" + homeName));
                    openHomes(p, page);
                } else {
                    p.closeInventory();
                    p.performCommand("home " + homeName);
                }
            });
        }
        add(holder, 46, item(Material.ARROW, "&7رجوع للقائمة الرئيسية"), this::openMain);
        add(holder, 49, item(Material.OAK_SIGN, "&a&lحفظ بيت جديد", "&7يحفظ موقعك الحالي باسم تلقائي", "&eاضغط للحفظ"), p -> {
            Map<String, org.bukkit.Location> playerHomes = plugin.getHomes(p.getUniqueId());
            int limit = plugin.getConfig().getInt("max-homes", 10);
            if (playerHomes.size() >= limit) {
                p.sendMessage(plugin.message("&cوصلت للحد الأقصى للبيوت (&e" + limit + "&c)."));
                return;
            }
            int index = 1;
            while (playerHomes.containsKey("home-" + index)) index++;
            String newName = "home-" + index;
            playerHomes.put(newName, p.getLocation());
            plugin.saveData();
            p.sendMessage(plugin.message("&aتم حفظ بيتك باسم &e" + newName));
            openHomes(p, page);
        });
        add(holder, 53, item(Material.BARRIER, "&cإغلاق"), Player::closeInventory);
        if (page > 0) add(holder, 45, item(Material.ARROW, "&eالصفحة السابقة"), p -> openHomes(p, page - 1));
        if ((page + 1) * 28 < homes.size()) add(holder, 52, item(Material.ARROW, "&eالصفحة التالية"), p -> openHomes(p, page + 1));
        player.openInventory(holder.inventory);
    }

    private void openTravel(Player player) {
        MenuHolder holder = menu("&b&lالتنقل", 45, "travel", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 11, item(Material.RED_BED, "&cبيوتي", "&7إدارة البيوت المحفوظة"), p -> openHomes(p, 0));
        add(holder, 13, item(Material.LODESTONE, "&bالوارب", "&7استعرض نقاط الانتقال"), p -> openWarps(p, 0));
        add(holder, 15, item(Material.BEACON, "&eالسبون", "&7العودة إلى نقطة البداية"), p -> run(p, "spawn"));
        add(holder, 20, item(Material.COMPASS, "&aانتقال عشوائي", "&7اكتشف مكاناً جديداً"), p -> run(p, "rtp"));
        add(holder, 24, item(Material.RECOVERY_COMPASS, "&6العودة لآخر موت", "&7ارجع إلى موقع آخر وفاة"), p -> run(p, "back"));
        add(holder, 40, item(Material.ARROW, "&7رجوع"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openWarps(Player player, int page) {
        YamlConfiguration data = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "systems.yml"));
        ConfigurationSection section = data.getConfigurationSection("warps");
        List<String> warps = section == null ? new ArrayList<>() : new ArrayList<>(section.getKeys(false));
        warps.sort(String.CASE_INSENSITIVE_ORDER);
        MenuHolder holder = menu("&b&lالوارب &8• &7صفحة " + (page + 1), 54, "warps", page);
        frame(holder, Material.GRAY_STAINED_GLASS_PANE);
        int[] slots = contentSlots();
        for (int i = page * slots.length; i < Math.min((page + 1) * slots.length, warps.size()); i++) {
            String warp = warps.get(i);
            add(holder, slots[i - page * slots.length], item(Material.LODESTONE, "&b&l" + warp, "&7اضغط للانتقال إلى هذا المكان"), p -> run(p, "warp " + warp));
        }
        add(holder, 45, item(Material.ARROW, "&7رجوع للتنقل"), this::openTravel);
        addPageControls(holder, page, warps.size(), slots.length, p -> openWarps(p, page - 1), p -> openWarps(p, page + 1));
        player.openInventory(holder.inventory);
    }

    private void openPlayers(Player player, int page) {
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.remove(player);
        online.sort(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER));
        MenuHolder holder = menu("&d&lاللاعبون وطلبات TPA &8• &7صفحة " + (page + 1), 54, "players", page);
        frame(holder, Material.GRAY_STAINED_GLASS_PANE);
        int[] slots = contentSlots();
        for (int i = page * slots.length; i < Math.min((page + 1) * slots.length, online.size()); i++) {
            Player target = online.get(i);
            add(holder, slots[i - page * slots.length], head(target, "&d&l" + target.getName(), "&7المستوى: &f" + target.getLevel(), "", "&aكليك يسار: اطلب الانتقال إليه", "&eكليك يمين: اطلبه إليك"), p -> {
                String request = holder.lastClick == ClickType.RIGHT || holder.lastClick == ClickType.SHIFT_RIGHT ? "tpahere " : "tpa ";
                run(p, request + target.getName());
            });
        }
        add(holder, 45, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        addPageControls(holder, page, online.size(), slots.length, p -> openPlayers(p, page - 1), p -> openPlayers(p, page + 1));
        add(holder, 49, item(Material.LIME_DYE, "&aقبول طلب الانتقال", "&7قبول أحدث طلب وصلك"), p -> run(p, "tpaccept"));
        add(holder, 50, item(Material.RED_DYE, "&cرفض طلب الانتقال", "&7رفض أحدث طلب وصلك"), p -> run(p, "tpdeny"));
        player.openInventory(holder.inventory);
    }

    private void openEconomy(Player player) {
        MenuHolder holder = menu("&6&lالمحفظة والمتجر", 45, "economy", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 13, item(Material.GOLD_INGOT, "&6&lرصيدك", "&7المبلغ المتاح", "&e" + plugin.formatMoney(plugin.getBalance(player)) + " coins"), p -> p.sendMessage(plugin.message("&6رصيدك: &e" + plugin.formatMoney(plugin.getBalance(p)))));
        add(holder, 20, item(Material.EMERALD, "&aفتح المتجر", "&7اشترِ أو بِع أغراضك"), p -> run(p, "shop"));
        add(holder, 24, item(Material.PAPER, "&eإرسال المال", "&7استخدم: &f/pay <اللاعب> <المبلغ>", "&7مثال: &f/pay Steve 100"), p -> { p.closeInventory(); p.sendMessage(plugin.message("&eاستخدم &f/pay <اللاعب> <المبلغ> &eلإرسال المال.")); });
        add(holder, 40, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openProfile(Player player) {
        MenuHolder holder = menu("&b&lملفي الشخصي", 27, "profile", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 11, playerHead(player, "&b&l" + player.getName(), "&7وقت اللعب: &f" + formatTicks(player.getStatistic(Statistic.PLAY_ONE_MINUTE)), "&7الخبرة: &f" + player.getTotalExperience()), p -> {});
        add(holder, 13, item(Material.EXPERIENCE_BOTTLE, "&aالإحصائيات", "&7المستوى: &f" + player.getLevel(), "&7الصحة: &f" + (int) player.getHealth(), "&7الجوع: &f" + player.getFoodLevel()), p -> {});
        add(holder, 15, item(Material.GOLD_INGOT, "&6المحفظة", "&7الرصيد: &e" + plugin.formatMoney(player.getBalance())), this::openEconomy);
        add(holder, 22, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openUtilities(Player player) {
        MenuHolder holder = menu("&a&lالأدوات والخدمات", 54, "utilities", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 10, item(Material.ENDER_CHEST, "&5صندوق النهاية"), p -> run(p, "enderchest"));
        add(holder, 12, item(Material.CRAFTING_TABLE, "&aطاولة التصنيع"), p -> run(p, "craft"));
        add(holder, 14, item(Material.CHEST, "&6عدة البداية", "&7تتجدد كل 24 ساعة"), p -> run(p, "kit starter"));
        add(holder, 16, item(Material.SUNFLOWER, "&eالمكافأة اليومية"), p -> run(p, "daily"));
        add(holder, 28, item(Material.BREAD, "&aإشباع", "&7يتطلب صلاحية blixcorn.feed"), p -> run(p, "feed"));
        add(holder, 30, item(Material.GOLDEN_APPLE, "&cعلاج", "&7يتطلب صلاحية blixcorn.heal"), p -> run(p, "heal"));
        add(holder, 32, item(Material.FEATHER, "&bالطيران", "&7يتطلب صلاحية blixcorn.fly"), p -> run(p, "fly"));
        add(holder, 34, item(Material.CAULDRON, "&8سلة المهملات"), p -> run(p, "trash"));
        add(holder, 37, item(Material.ANVIL, "&7إصلاح الأداة", "&7يتطلب صلاحية blixcorn.repair"), p -> run(p, "repair"));
        add(holder, 39, item(Material.PLAYER_HEAD, "&dالقبعة", "&7استخدم العنصر بيدك كقبعة"), p -> run(p, "hat"));
        add(holder, 41, item(Material.CLOCK, "&eوقت شخصي: نهار"), p -> run(p, "ptime day"));
        add(holder, 43, item(Material.PAPER, "&bفحص الاتصال"), p -> run(p, "ping"));
        add(holder, 49, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void openServer(Player player) {
        MenuHolder holder = menu("&e&lمعلومات السيرفر", 27, "server", 0);
        frame(holder, Material.BLACK_STAINED_GLASS_PANE);
        add(holder, 11, item(Material.BOOK, "&eقوانين السيرفر", "&7اقرأ قواعد اللعب"), p -> run(p, "rules"));
        add(holder, 13, item(Material.PLAYER_HEAD, "&aاللاعبون المتصلون", "&7العدد الحالي: &f" + Bukkit.getOnlinePlayers().size()), p -> openPlayers(p, 0));
        add(holder, 15, item(Material.COMPASS, "&bالأنظمة", "&7بيوت، متاجر، اقتصاد، TPA، واربات", "&7مكافآت يومية وأدوات متنوعة"), p -> {});
        add(holder, 22, item(Material.ARROW, "&7رجوع للقائمة"), this::openMain);
        player.openInventory(holder.inventory);
    }

    private void addPageControls(MenuHolder holder, int page, int count, int pageSize, Consumer<Player> previous, Consumer<Player> next) {
        if (page > 0) add(holder, 48, item(Material.ARROW, "&eالصفحة السابقة"), previous);
        if ((page + 1) * pageSize < count) add(holder, 52, item(Material.ARROW, "&eالصفحة التالية"), next);
        add(holder, 53, item(Material.BARRIER, "&cإغلاق"), Player::closeInventory);
    }

    @EventHandler public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory() || !(event.getWhoClicked() instanceof Player player)) return;
        holder.lastClick = event.getClick();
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
    private void frame(MenuHolder holder, Material material) {
        ItemStack pane = item(material, " ");
        for (int slot = 0; slot < holder.inventory.getSize(); slot++) holder.inventory.setItem(slot, pane);
    }
    private void add(MenuHolder holder, int slot, ItemStack stack, Consumer<Player> action) { holder.inventory.setItem(slot, stack); holder.actions.put(slot, action); }
    private ItemStack item(Material material, String name, String... lore) {
        ItemStack stack = new ItemStack(material); ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(plugin.message(name));
        if (lore.length > 0) meta.setLore(Arrays.stream(lore).map(plugin::message).toList());
        stack.setItemMeta(meta); return stack;
    }
    private ItemStack playerHead(Player player, String name, String... lore) {
        ItemStack stack = new ItemStack(Material.PLAYER_HEAD); SkullMeta meta = (SkullMeta) stack.getItemMeta();
        meta.setOwningPlayer(player); meta.setDisplayName(plugin.message(name));
        if (lore.length > 0) meta.setLore(Arrays.stream(lore).map(plugin::message).toList());
        stack.setItemMeta(meta); return stack;
    }
    private ItemStack head(Player player, String name, String... lore) { return playerHead(player, name, lore); }
    private int[] contentSlots() { return new int[]{10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34,37,38,39,40,41,42,43}; }
    private void run(Player player, String command) { player.closeInventory(); player.performCommand(command); }
    private String formatTicks(int ticks) { long minutes = ticks / 20L / 60L; return (minutes / 60) + "h " + (minutes % 60) + "m"; }

    private static final class MenuHolder implements InventoryHolder {
        private final String type;
        private final int page;
        private final Map<Integer, Consumer<Player>> actions = new HashMap<>();
        private Inventory inventory;
        private ClickType lastClick = ClickType.LEFT;
        private MenuHolder(String type, int page) { this.type = type; this.page = page; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
