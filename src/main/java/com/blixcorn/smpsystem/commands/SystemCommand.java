package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/** Extra quality-of-life systems, kept together to keep the plugin dependency-free. */
public final class SystemCommand implements CommandExecutor, Listener {
    public static final List<String> COMMANDS = List.of(
            "spawn", "setspawn", "back", "warp", "setwarp", "delwarp", "warps",
            "msg", "reply", "feed", "heal", "fly", "enderchest", "craft", "trash",
            "kit", "daily", "rtp", "near", "ping", "repair", "hat", "ptime", "sun", "rain", "rules"
    );
    private final BlixCornSMP plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Map<UUID, UUID> lastMessaged = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public SystemCommand(BlixCornSMP plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "systems.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    @EventHandler public void onDeath(PlayerDeathEvent event) {
        data.set("back." + event.getEntity().getUniqueId(), event.getEntity().getLocation());
        save();
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        event.setJoinMessage(plugin.message("&8[&a+&8] &f" + event.getPlayer().getName()));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (!(sender instanceof Player player) && !List.of("setspawn", "setwarp", "delwarp", "warps", "sun", "rain", "rules").contains(name)) {
            sender.sendMessage(plugin.message("&cهذا الأمر للاعبين فقط.")); return true;
        }
        Player p = sender instanceof Player ? (Player) sender : null;
        switch (name) {
            case "setspawn" -> { if (!requirePermission(sender, "blixcorn.admin")) return true; data.set("spawn", p == null ? null : p.getLocation()); save(); sender.sendMessage(plugin.message("&aتم تحديد نقطة السبون.")); }
            case "spawn" -> teleportStored(p, "spawn", "&aتم نقلك إلى السبون.");
            case "back" -> teleportStored(p, "back." + p.getUniqueId(), "&aرجعت إلى آخر مكان موت.");
            case "setwarp" -> {
                if (!requirePermission(sender, "blixcorn.admin")) return true;
                if (args.length != 1 || !validName(args[0])) { sender.sendMessage(plugin.message("&cالاستخدام: /setwarp <name>")); return true; }
                data.set("warps." + args[0].toLowerCase(Locale.ROOT), p == null ? null : p.getLocation()); save(); sender.sendMessage(plugin.message("&aتم إنشاء warp: &e" + args[0]));
            }
            case "delwarp" -> {
                if (!requirePermission(sender, "blixcorn.admin")) return true;
                if (args.length != 1) { sender.sendMessage(plugin.message("&cالاستخدام: /delwarp <name>")); return true; }
                data.set("warps." + args[0].toLowerCase(Locale.ROOT), null); save(); sender.sendMessage(plugin.message("&aتم حذف warp إذا كان موجوداً."));
            }
            case "warp" -> {
                if (args.length != 1) { p.sendMessage(plugin.message("&cالاستخدام: /warp <name>")); return true; }
                teleportStored(p, "warps." + args[0].toLowerCase(Locale.ROOT), "&aتم نقلك إلى &e" + args[0] + "&a.");
            }
            case "warps" -> {
                var section = data.getConfigurationSection("warps");
                sender.sendMessage(plugin.message(section == null || section.getKeys(false).isEmpty() ? "&7ما فيه warps حالياً." : "&6Warps: &e" + String.join("&7, &e", section.getKeys(false))));
            }
            case "msg" -> message(p, args);
            case "reply" -> reply(p, args);
            case "feed" -> { if (p.hasPermission("blixcorn.feed") || p.hasPermission("blixcorn.admin")) { p.setFoodLevel(20); p.setSaturation(20); p.sendMessage(plugin.message("&aتم إشباعك.")); } else noPermission(p); }
            case "heal" -> { if (p.hasPermission("blixcorn.heal") || p.hasPermission("blixcorn.admin")) { p.setHealth(p.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH).getValue()); p.setFireTicks(0); p.sendMessage(plugin.message("&aتم علاجك.")); } else noPermission(p); }
            case "fly" -> { if (p.hasPermission("blixcorn.fly") || p.hasPermission("blixcorn.admin")) { if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) { p.sendMessage(plugin.message("&cالطيران متاح من وضع البقاء فقط.")); return true; } p.setAllowFlight(!p.getAllowFlight()); if (!p.getAllowFlight()) p.setFlying(false); p.sendMessage(plugin.message("&aالطيران: " + (p.getAllowFlight() ? "مفعل" : "متوقف"))); } else noPermission(p); }
            case "enderchest" -> p.openInventory(p.getEnderChest());
            case "craft" -> p.openWorkbench(null, true);
            case "trash" -> p.openInventory(Bukkit.createInventory(null, 27, plugin.message("&8سلة المهملات")));
            case "kit" -> giveKit(p, args);
            case "daily" -> daily(p);
            case "rtp" -> randomTeleport(p);
            case "near" -> nearby(p);
            case "ping" -> p.sendMessage(plugin.message("&aPing: &e" + p.getPing() + "ms"));
            case "repair" -> repair(p);
            case "hat" -> hat(p);
            case "ptime" -> ptime(p, args);
            case "sun" -> weather(sender, args, false);
            case "rain" -> weather(sender, args, true);
            case "rules" -> rules(sender);
            default -> sender.sendMessage(plugin.message("&cأمر غير معروف."));
        }
        return true;
    }

    private boolean requirePermission(CommandSender sender, String permission) {
        if (sender.hasPermission(permission)) return true;
        sender.sendMessage(plugin.message("&cما عندك صلاحية.")); return false;
    }
    private void noPermission(Player player) { player.sendMessage(plugin.message("&cما عندك صلاحية.")); }
    private boolean validName(String value) { return value.matches("[A-Za-z0-9_-]{1,24}"); }
    private void teleportStored(Player player, String path, String success) {
        Location location = data.getLocation(path);
        if (location == null || location.getWorld() == null) { player.sendMessage(plugin.message("&cالموقع غير موجود.")); return; }
        player.teleport(location); player.sendMessage(plugin.message(success));
    }
    private void save() {
        try { if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs(); data.save(file); }
        catch (IOException e) { plugin.getLogger().severe("Could not save systems.yml: " + e.getMessage()); }
    }
    private void message(Player sender, String[] args) {
        if (args.length < 2) { sender.sendMessage(plugin.message("&c/msg <player> <message>")); return; }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) { sender.sendMessage(plugin.message("&cاللاعب غير موجود أو غير متصل.")); return; }
        String text = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        sender.sendMessage(plugin.message("&d[أنت -> " + target.getName() + "] &f" + text));
        target.sendMessage(plugin.message("&d[" + sender.getName() + " -> أنت] &f" + text));
        lastMessaged.put(sender.getUniqueId(), target.getUniqueId()); lastMessaged.put(target.getUniqueId(), sender.getUniqueId());
    }
    private void reply(Player sender, String[] args) {
        if (args.length == 0) { sender.sendMessage(plugin.message("&cاكتب /reply <message>")); return; }
        UUID id = lastMessaged.get(sender.getUniqueId()); Player target = id == null ? null : Bukkit.getPlayer(id);
        if (target == null) { sender.sendMessage(plugin.message("&cما عندك محادثة للرد عليها.")); return; }
        message(sender, prepend(target.getName(), args));
    }
    private String[] prepend(String first, String[] rest) { String[] out = new String[rest.length + 1]; out[0] = first; System.arraycopy(rest, 0, out, 1, rest.length); return out; }
    private void giveKit(Player player, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("starter")) { player.sendMessage(plugin.message("&eالعدة المتاحة: &astarter")); return; }
        long now = System.currentTimeMillis(), last = data.getLong("kit." + player.getUniqueId());
        if (now - last < 24 * 60 * 60 * 1000L) { player.sendMessage(plugin.message("&cاستلمت العدة مؤخراً.")); return; }
        player.getInventory().addItem(new ItemStack(Material.STONE_SWORD), new ItemStack(Material.STONE_PICKAXE), new ItemStack(Material.BREAD, 16), new ItemStack(Material.TORCH, 16));
        data.set("kit." + player.getUniqueId(), now); save(); player.sendMessage(plugin.message("&aاستلمت عدة البداية!"));
    }
    private void daily(Player player) {
        long now = System.currentTimeMillis(), last = data.getLong("daily." + player.getUniqueId());
        if (now - last < 24 * 60 * 60 * 1000L) { player.sendMessage(plugin.message("&cاستلمت مكافأتك اليومية بالفعل.")); return; }
        double reward = plugin.getConfig().getDouble("daily-reward", 250.0);
        plugin.setBalance(player.getUniqueId(), plugin.getBalance(player) + reward); plugin.saveData();
        data.set("daily." + player.getUniqueId(), now); save();
        player.sendMessage(plugin.message("&6مكافأتك اليومية: &e" + plugin.formatMoney(reward)));
    }
    private void randomTeleport(Player player) {
        long now = System.currentTimeMillis(), last = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now - last < 5 * 60 * 1000L) { player.sendMessage(plugin.message("&cانتظر قليلاً قبل RTP مرة أخرى.")); return; }
        World world = player.getWorld();
        for (int i = 0; i < 20; i++) {
            int x = ThreadLocalRandom.current().nextInt(-4000, 4001), z = ThreadLocalRandom.current().nextInt(-4000, 4001);
            int y = world.getHighestBlockYAt(x, z);
            Location destination = new Location(world, x + .5, y + 1, z + .5);
            if (y > world.getMinHeight() && destination.getBlock().getType().isAir() && destination.clone().add(0, 1, 0).getBlock().getType().isAir() && world.getWorldBorder().isInside(destination)) {
                player.teleport(destination); cooldowns.put(player.getUniqueId(), now); player.sendMessage(plugin.message("&aتم نقلك لمكان عشوائي.")); return;
            }
        }
        player.sendMessage(plugin.message("&cما لقينا مكان مناسب، حاول مرة ثانية."));
    }
    private void nearby(Player player) {
        List<String> names = new ArrayList<>();
        for (Player other : player.getWorld().getPlayers()) if (!other.equals(player) && other.getLocation().distanceSquared(player.getLocation()) <= 2500) names.add(other.getName() + " (" + (int) other.getLocation().distance(player.getLocation()) + "m)");
        player.sendMessage(plugin.message(names.isEmpty() ? "&7ما فيه لاعبين قريبين." : "&6القريبون: &e" + String.join("&7, &e", names)));
    }
    private void repair(Player player) {
        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir() || !(item.getItemMeta() instanceof Damageable damageable) || damageable.getDamage() == 0) { player.sendMessage(plugin.message("&cامسك أداة متضررة بيدك.")); return; }
        if (!player.hasPermission("blixcorn.repair") && !player.hasPermission("blixcorn.admin")) { noPermission(player); return; }
        damageable.setDamage(0); item.setItemMeta(damageable); player.sendMessage(plugin.message("&aتم إصلاح العنصر."));
    }
    private void hat(Player player) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) { player.sendMessage(plugin.message("&cامسك العنصر الذي تريده كقبعة.")); return; }
        ItemStack old = player.getInventory().getHelmet();
        player.getInventory().setHelmet(hand.clone()); player.getInventory().setItemInMainHand(old == null ? new ItemStack(Material.AIR) : old);
        player.sendMessage(plugin.message("&aتم تبديل القبعة."));
    }
    private void ptime(Player player, String[] args) {
        if (args.length != 1 || !(args[0].equalsIgnoreCase("day") || args[0].equalsIgnoreCase("night") || args[0].equalsIgnoreCase("reset"))) { player.sendMessage(plugin.message("&c/ptime <day|night|reset>")); return; }
        if (args[0].equalsIgnoreCase("reset")) player.resetPlayerTime();
        else player.setPlayerTime(args[0].equalsIgnoreCase("day") ? 1000 : 13000, false);
        player.sendMessage(plugin.message("&aتم تحديث وقتك الشخصي."));
    }
    private void weather(CommandSender sender, String[] args, boolean raining) {
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return; }
        if (!requirePermission(sender, "blixcorn.admin")) return;
        player.getWorld().setStorm(raining); player.getWorld().setThundering(false);
        player.sendMessage(plugin.message(raining ? "&bتم تشغيل المطر." : "&eتم إيقاف المطر."));
    }
    private void rules(CommandSender sender) {
        sender.sendMessage(plugin.message("&6&lقوانين السيرفر\n&e1. احترم الجميع.\n&e2. ممنوع الغش أو استغلال الثغرات.\n&e3. لا تسرق أو تخرب ممتلكات اللاعبين.\n&e4. استمتع باللعب!"));
    }
}
