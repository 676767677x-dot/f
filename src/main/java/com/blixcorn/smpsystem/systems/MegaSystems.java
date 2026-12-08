package com.blixcorn.smpsystem.systems;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Statistic;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/** Optional all-in-one SMP systems implemented without hard dependencies on Vault/PAPI. */
public final class MegaSystems implements Listener, CommandExecutor {
    public static final List<String> COMMANDS = List.of("eco", "sell", "bounty", "bounties", "shards", "leaderboard", "team", "afk", "keyall", "clearlag", "profile", "settings", "statswipe", "amethyst");
    private final BlixCornSMP plugin;
    private final File file;
    private final YamlConfiguration data;
    private final Set<UUID> afk = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastMove = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> scoreboardVisible = new ConcurrentHashMap<>();
    private final Map<UUID, String> sellMenus = new ConcurrentHashMap<>();
    private int refreshTask;

    public MegaSystems(BlixCornSMP plugin) {
        this.plugin = plugin;
        file = new File(plugin.getDataFolder(), "systems.yml");
        data = YamlConfiguration.loadConfiguration(file);
    }

    public void start() {
        refreshTask = Bukkit.getScheduler().scheduleSyncRepeatingTask(plugin, this::refreshPlayerDisplays, 20L, 40L);
        hookVault();
    }

    public void stop() { if (refreshTask != 0) Bukkit.getScheduler().cancelTask(refreshTask); save(); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase(Locale.ROOT);
        Player player = sender instanceof Player p ? p : null;
        switch (cmd) {
            case "eco" -> economyAdmin(sender, args);
            case "sell" -> { if (player == null) { playersOnly(sender); break; } openSell(player); }
            case "bounty" -> bounty(sender, args);
            case "bounties" -> showBounties(sender);
            case "shards" -> shards(sender, args);
            case "leaderboard" -> leaderboard(sender, args);
            case "team" -> team(sender, args);
            case "afk" -> { if (player == null) playersOnly(sender); else toggleAfk(player); }
            case "keyall" -> keyAll(sender, args);
            case "clearlag" -> clearLag(sender);
            case "profile" -> { if (player == null) playersOnly(sender); else profile(player, args); }
            case "settings" -> { if (player == null) playersOnly(sender); else openSettings(player); }
            case "statswipe" -> statsWipe(sender, args);
            case "amethyst" -> amethyst(player);
            default -> sender.sendMessage(msg("language.unknown-command", "&cUnknown command."));
        }
        return true;
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        lastMove.put(p.getUniqueId(), System.currentTimeMillis());
        scoreboardVisible.putIfAbsent(p.getUniqueId(), true);
        updateTab(p);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) { afk.remove(event.getPlayer().getUniqueId()); lastMove.remove(event.getPlayer().getUniqueId()); }
    @EventHandler public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null || (event.getFrom().getBlockX() == event.getTo().getBlockX() && event.getFrom().getBlockY() == event.getTo().getBlockY() && event.getFrom().getBlockZ() == event.getTo().getBlockZ())) return;
        UUID id = event.getPlayer().getUniqueId(); lastMove.put(id, System.currentTimeMillis());
        if (afk.remove(id)) Bukkit.broadcastMessage(color(plugin.getConfig().getString("afk.return-message", "&e{player} is no longer AFK.").replace("{player}", event.getPlayer().getName())));
    }
    @EventHandler public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity(); Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;
        double reward = plugin.getConfig().getDouble("shards.kill-reward", 1);
        if (reward > 0) addShards(killer.getUniqueId(), (long) reward);
        double amount = data.getDouble("bounties." + victim.getUniqueId(), 0);
        if (amount > 0) {
            data.set("bounties." + victim.getUniqueId(), null);
            plugin.setBalance(killer.getUniqueId(), plugin.getBalance(killer) + amount);
            killer.sendMessage(msg("bounty.claim-message", "&6You claimed &e{amount} &6for eliminating &f{player}.").replace("{amount}", plugin.formatMoney(amount)).replace("{player}", victim.getName()));
            save(); plugin.saveData();
        }
    }
    @EventHandler public void onChat(AsyncPlayerChatEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        if (afk.contains(id)) { afk.remove(id); Bukkit.getScheduler().runTask(plugin, () -> Bukkit.broadcastMessage(color(plugin.getConfig().getString("afk.return-message", "&e{player} is no longer AFK.").replace("{player}", event.getPlayer().getName())))); }
    }

    private void economyAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("blixcorn.economy.admin")) { sender.sendMessage(msg("language.no-permission", "&cNo permission.")); return; }
        if (args.length < 3) { sender.sendMessage(color("&eUsage: /eco <set|add|take> <player> <amount>")); return; }
        OfflineTarget target = findTarget(args[1]);
        if (target == null) { sender.sendMessage(msg("language.unknown-player", "&cPlayer not found.")); return; }
        double amount;
        try { amount = Double.parseDouble(args[2]); } catch (NumberFormatException ex) { sender.sendMessage(color("&cInvalid amount.")); return; }
        if (!Double.isFinite(amount) || amount < 0) { sender.sendMessage(color("&cAmount must be a positive finite number.")); return; }
        double balance = plugin.getBalance(target.uuid);
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> balance = amount;
            case "add" -> balance += amount;
            case "take" -> balance = Math.max(0, balance - amount);
            default -> { sender.sendMessage(color("&eUsage: /eco <set|add|take> <player> <amount>")); return; }
        }
        plugin.setBalance(target.uuid, balance); plugin.saveData();
        sender.sendMessage(color("&aUpdated &f" + target.name + "&a balance: &e" + plugin.formatMoney(balance)));
    }

    private void bounty(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { playersOnly(sender); return; }
        if (!plugin.getConfig().getBoolean("bounty.enabled", true)) { p.sendMessage(color("&cBounties are disabled.")); return; }
        if (args.length != 2) { p.sendMessage(color("&eUsage: /bounty <player> <amount>")); return; }
        OfflineTarget target = findTarget(args[0]);
        if (target == null || target.uuid.equals(p.getUniqueId())) { p.sendMessage(color("&cChoose another valid player.")); return; }
        double amount;
        try { amount = Double.parseDouble(args[1]); } catch (NumberFormatException ex) { p.sendMessage(color("&cInvalid amount.")); return; }
        double min = plugin.getConfig().getDouble("bounty.minimum", 100), max = plugin.getConfig().getDouble("bounty.maximum", 1000000);
        if (!Double.isFinite(amount) || amount < min || amount > max || plugin.getBalance(p) < amount) { p.sendMessage(color("&cInvalid bounty amount or insufficient funds.")); return; }
        plugin.setBalance(p.getUniqueId(), plugin.getBalance(p) - amount);
        String path = "bounties." + target.uuid;
        data.set(path, data.getDouble(path) + amount); data.set("bounty-names." + target.uuid, target.name);
        save(); plugin.saveData();
        p.sendMessage(color("&aBounty placed on &f" + target.name + " &afor &6" + plugin.formatMoney(data.getDouble(path))));
    }
    private void showBounties(CommandSender sender) {
        var section = data.getConfigurationSection("bounties");
        if (section == null || section.getKeys(false).isEmpty()) { sender.sendMessage(color("&7There are no active bounties.")); return; }
        sender.sendMessage(color("&6&lACTIVE BOUNTIES"));
        section.getKeys(false).stream().sorted(Comparator.comparingDouble((String key) -> data.getDouble("bounties." + key)).reversed()).limit(10).forEach(id -> sender.sendMessage(color("&e" + data.getString("bounty-names." + id, id) + " &7— &6" + plugin.formatMoney(data.getDouble("bounties." + id)))));
    }

    private void openSell(Player player) {
        SellHolder holder = new SellHolder();
        Inventory inv = Bukkit.createInventory(holder, 54, color(plugin.getConfig().getString("sell-menu.title", "&8&lSELL ITEMS")));
        holder.inv = inv;
        ItemStack pane = named(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) inv.setItem(i, pane);
        int slot = 10;
        for (Map<?, ?> row : plugin.getConfig().getMapList("shop.items")) {
            Object sellValue = row.get("sell"), materialValue = row.get("material");
            if (sellValue == null || materialValue == null) continue;
            try {
                Material material = Material.valueOf(String.valueOf(materialValue).toUpperCase(Locale.ROOT));
                double unitPrice = Double.parseDouble(String.valueOf(sellValue));
                if (unitPrice <= 0) continue;
                ItemStack display = named(material, "&a" + pretty(material.name()), "&7Sell all matching items", "&eUnit price: &6" + plugin.formatMoney(unitPrice), "&aClick to sell");
                inv.setItem(slot++, display);
                if (slot % 9 == 8) slot += 2;
                if (slot >= 44) break;
                holder.sellPrices.put(material, unitPrice);
            } catch (IllegalArgumentException ignored) { }
        }
        inv.setItem(49, named(Material.GOLD_INGOT, "&6Balance: &e" + plugin.formatMoney(plugin.getBalance(player))));
        inv.setItem(45, named(Material.ARROW, "&7Close"));
        sellMenus.put(player.getUniqueId(), "sell"); player.openInventory(inv);
    }
    @EventHandler public void onSellClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof SellHolder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player p) || event.getClickedInventory() != event.getView().getTopInventory()) return;
        Material material = event.getCurrentItem() == null ? Material.AIR : event.getCurrentItem().getType();
        if (material == Material.ARROW) { p.closeInventory(); return; }
        Double unit = holder.sellPrices.get(material);
        if (unit == null) return;
        int total = 0;
        for (ItemStack stack : p.getInventory().getStorageContents()) if (stack != null && stack.getType() == material) total += stack.getAmount();
        if (total == 0) { p.sendMessage(color(plugin.getConfig().getString("shop.no-items-message", "&cYou do not have this item."))); return; }
        for (int i = 0; i < p.getInventory().getStorageContents().length; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack != null && stack.getType() == material) p.getInventory().setItem(i, null);
        }
        double paid = unit * total;
        plugin.setBalance(p.getUniqueId(), plugin.getBalance(p) + paid); plugin.saveData();
        p.sendMessage(color(plugin.getConfig().getString("shop.sold-message", "&aSold &e{amount}x {item} &afor &e{price}").replace("{amount}", String.valueOf(total)).replace("{item}", pretty(material.name())).replace("{price}", plugin.formatMoney(paid))));
        openSell(p);
    }

    private void shards(CommandSender sender, String[] args) {
        if (args.length == 0) { if (sender instanceof Player p) sender.sendMessage(color("&dShards: &f" + data.getLong("shards." + p.getUniqueId()))); else sender.sendMessage(color("&cUsage: /shards <player>")); return; }
        if (args.length == 1) { OfflineTarget target = findTarget(args[0]); if (target == null) sender.sendMessage(msg("language.unknown-player", "&cPlayer not found.")); else sender.sendMessage(color("&d" + target.name + " has &f" + data.getLong("shards." + target.uuid) + " shards.")); return; }
        if (!sender.hasPermission("blixcorn.shards.admin") || args.length != 3) { sender.sendMessage(color("&eUsage: /shards <player> <add|set> <amount>")); return; }
        OfflineTarget target = findTarget(args[0]); if (target == null) { sender.sendMessage(msg("language.unknown-player", "&cPlayer not found.")); return; }
        long amount; try { amount = Long.parseLong(args[2]); } catch (NumberFormatException e) { sender.sendMessage(color("&cInvalid amount.")); return; }
        long current = data.getLong("shards." + target.uuid);
        if (args[1].equalsIgnoreCase("add")) current += amount; else if (args[1].equalsIgnoreCase("set")) current = amount; else { sender.sendMessage(color("&cUse add or set.")); return; }
        data.set("shards." + target.uuid, Math.max(0, current)); save(); sender.sendMessage(color("&aShards updated: &d" + Math.max(0, current)));
    }
    private void addShards(UUID id, long value) { data.set("shards." + id, data.getLong("shards." + id) + value); save(); }

    private void leaderboard(CommandSender sender, String[] args) {
        String type = args.length == 0 ? "money" : args[0].toLowerCase(Locale.ROOT);
        if (!type.equals("money") && !type.equals("shards")) { sender.sendMessage(color("&eUsage: /leaderboard <money|shards>")); return; }
        sender.sendMessage(color("&6&lTOP " + type.toUpperCase(Locale.ROOT)));
        List<OfflineTarget> players = new ArrayList<>();
        for (org.bukkit.OfflinePlayer p : Bukkit.getOfflinePlayers()) players.add(new OfflineTarget(p.getUniqueId(), Optional.ofNullable(p.getName()).orElse("Unknown")));
        players.sort(Comparator.comparingDouble((OfflineTarget p) -> type.equals("money") ? plugin.getBalance(p.uuid) : data.getLong("shards." + p.uuid)).reversed());
        for (int i = 0; i < Math.min(10, players.size()); i++) {
            OfflineTarget p = players.get(i); String value = type.equals("money") ? plugin.formatMoney(plugin.getBalance(p.uuid)) : String.valueOf(data.getLong("shards." + p.uuid));
            sender.sendMessage(color("&e#" + (i + 1) + " &f" + p.name + " &7— &6" + value));
        }
    }

    private void team(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { playersOnly(sender); return; }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) { sender.sendMessage(color("&e/team <create|invite|join|leave|info> [name/player]")); return; }
        UUID id = p.getUniqueId(); String current = data.getString("team-members." + id);
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "create" -> {
                if (args.length != 2 || !args[1].matches("[A-Za-z0-9_]{3,16}")) { p.sendMessage(color("&cTeam name must be 3-16 letters, numbers or _.")); return; }
                if (current != null || data.contains("teams." + args[1].toLowerCase(Locale.ROOT))) { p.sendMessage(color("&cYou are already in a team or that name is taken.")); return; }
                String key = args[1].toLowerCase(Locale.ROOT); data.set("teams." + key + ".name", args[1]); data.set("teams." + key + ".owner", id.toString()); data.set("teams." + key + ".members." + id, true); data.set("team-members." + id, key); save(); p.sendMessage(color("&aTeam created: &e" + args[1]));
            }
            case "invite" -> {
                if (current == null || args.length != 2) { p.sendMessage(color("&cYou must be in a team. Usage: /team invite <player>")); return; }
                String owner = data.getString("teams." + current + ".owner"); if (!id.toString().equals(owner)) { p.sendMessage(color("&cOnly the team owner can invite.")); return; }
                Player target = Bukkit.getPlayerExact(args[1]); if (target == null) { p.sendMessage(msg("language.unknown-player", "&cPlayer not found.")); return; }
                data.set("team-invites." + target.getUniqueId(), current); save(); target.sendMessage(color("&aYou were invited to team &e" + data.getString("teams." + current + ".name") + "&a. Use &f/team join"));
            }
            case "join" -> {
                String invite = data.getString("team-invites." + id); if (invite == null) { p.sendMessage(color("&cYou have no team invite.")); return; }
                if (current != null) { p.sendMessage(color("&cLeave your current team first.")); return; }
                data.set("teams." + invite + ".members." + id, true); data.set("team-members." + id, invite); data.set("team-invites." + id, null); save(); p.sendMessage(color("&aJoined the team."));
            }
            case "leave" -> {
                if (current == null) { p.sendMessage(color("&cYou are not in a team.")); return; }
                String owner = data.getString("teams." + current + ".owner"); data.set("teams." + current + ".members." + id, null); data.set("team-members." + id, null);
                if (id.toString().equals(owner)) data.set("teams." + current, null); save(); p.sendMessage(color("&eYou left your team."));
            }
            case "info" -> {
                if (current == null) { p.sendMessage(color("&cYou are not in a team.")); return; }
                var members = data.getConfigurationSection("teams." + current + ".members"); p.sendMessage(color("&6Team: &e" + data.getString("teams." + current + ".name") + " &7(" + (members == null ? 0 : members.getKeys(false).size()) + " members)"));
            }
            default -> p.sendMessage(color("&e/team <create|invite|join|leave|info> [name/player]"));
        }
    }

    private void toggleAfk(Player p) { UUID id = p.getUniqueId(); if (afk.add(id)) Bukkit.broadcastMessage(color(plugin.getConfig().getString("afk.afk-message", "&e{player} is now AFK.").replace("{player}", p.getName()))); else { afk.remove(id); Bukkit.broadcastMessage(color(plugin.getConfig().getString("afk.return-message", "&e{player} is no longer AFK.").replace("{player}", p.getName()))); } }
    private void keyAll(CommandSender sender, String[] args) {
        if (!sender.hasPermission("blixcorn.keyall")) { sender.sendMessage(msg("language.no-permission", "&cNo permission.")); return; }
        String materialName = plugin.getConfig().getString("keyall.material", "TRIPWIRE_HOOK");
        Material material; try { material = Material.valueOf(materialName.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException ex) { sender.sendMessage(color("&cInvalid keyall.material in config.")); return; }
        int amount = Math.max(1, plugin.getConfig().getInt("keyall.amount", 1));
        for (Player online : Bukkit.getOnlinePlayers()) {
            ItemStack key = named(material, plugin.getConfig().getString("keyall.name", "&6Server Key"), plugin.getConfig().getString("keyall.lore", "&7A reward for everyone"));
            key.setAmount(amount); online.getInventory().addItem(key).values().forEach(left -> online.getWorld().dropItemNaturally(online.getLocation(), left));
            online.sendMessage(color(plugin.getConfig().getString("keyall.message", "&6A key has been delivered to all online players!")));
        }
        sender.sendMessage(color("&aKey-all delivered to &e" + Bukkit.getOnlinePlayers().size() + " &aplayers."));
    }
    private void clearLag(CommandSender sender) {
        if (!sender.hasPermission("blixcorn.clearlag")) { sender.sendMessage(msg("language.no-permission", "&cNo permission.")); return; }
        int removed = 0;
        for (World world : Bukkit.getWorlds()) for (Entity entity : world.getEntities()) {
            if (entity instanceof Item || entity instanceof ExperienceOrb) { entity.remove(); removed++; }
        }
        Bukkit.broadcastMessage(color(plugin.getConfig().getString("clearlag.message", "&aCleared &e{count} &aitem entities.").replace("{count}", String.valueOf(removed))));
    }
    private void profile(Player viewer, String[] args) {
        Player target = args.length == 0 ? viewer : Bukkit.getPlayerExact(args[0]);
        if (target == null) { viewer.sendMessage(msg("language.unknown-player", "&cPlayer not found or offline.")); return; }
        Inventory inv = Bukkit.createInventory(null, 27, color("&8&lPROFILE &7» &b" + target.getName()));
        inv.setItem(11, named(Material.PLAYER_HEAD, "&b" + target.getName(), "&7Level: &f" + target.getLevel(), "&7Health: &f" + (int) target.getHealth(), "&7Ping: &f" + target.getPing() + "ms"));
        inv.setItem(13, named(Material.GOLD_INGOT, "&6Economy", "&7Balance: &e" + plugin.formatMoney(plugin.getBalance(target)), "&7Shards: &d" + data.getLong("shards." + target.getUniqueId())));
        inv.setItem(15, named(Material.PAPER, "&aStatistics", "&7Playtime: &f" + target.getStatistic(Statistic.PLAY_ONE_MINUTE) / 20 / 3600 + " hours", "&7Deaths: &f" + target.getStatistic(Statistic.DEATHS), "&7Kills: &f" + target.getStatistic(Statistic.PLAYER_KILLS)));
        viewer.openInventory(inv);
    }
    private void openSettings(Player p) {
        SettingsHolder holder = new SettingsHolder(); Inventory inv = Bukkit.createInventory(holder, 27, color("&8&lPLAYER SETTINGS")); holder.inv = inv;
        for (int i = 0; i < 27; i++) inv.setItem(i, named(Material.BLACK_STAINED_GLASS_PANE, " "));
        boolean enabled = scoreboardVisible.getOrDefault(p.getUniqueId(), true);
        inv.setItem(11, named(enabled ? Material.LIME_DYE : Material.GRAY_DYE, "&aScoreboard: " + (enabled ? "&fON" : "&cOFF"), "&7Click to toggle"));
        inv.setItem(13, named(Material.PAPER, "&eChat settings", "&7Coming soon"));
        inv.setItem(15, named(Material.BARRIER, "&cClose"));
        p.openInventory(inv);
    }
    @EventHandler public void onSettingsClick(org.bukkit.event.inventory.InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof SettingsHolder)) return;
        event.setCancelled(true); if (!(event.getWhoClicked() instanceof Player p) || event.getClickedInventory() != event.getView().getTopInventory()) return;
        if (event.getRawSlot() == 11) { boolean on = !scoreboardVisible.getOrDefault(p.getUniqueId(), true); scoreboardVisible.put(p.getUniqueId(), on); updateBoard(p); openSettings(p); }
        if (event.getRawSlot() == 15) p.closeInventory();
    }
    private void statsWipe(CommandSender sender, String[] args) {
        if (!sender.hasPermission("blixcorn.statswipe")) { sender.sendMessage(msg("language.no-permission", "&cNo permission.")); return; }
        if (args.length != 1) { sender.sendMessage(color("&e/statswipe <online-player>")); return; }
        Player target = Bukkit.getPlayerExact(args[0]); if (target == null) { sender.sendMessage(msg("language.unknown-player", "&cPlayer not found.")); return; }
        for (Statistic statistic : Statistic.values()) try {
            if (statistic.getType() == org.bukkit.Statistic.Type.UNTYPED) target.setStatistic(statistic, 0);
        } catch (IllegalArgumentException ignored) { }
        sender.sendMessage(color("&aStatistics wiped for &f" + target.getName() + "&a."));
    }
    private void amethyst(Player p) {
        if (p == null) return;
        if (!p.hasPermission("blixcorn.amethyst") && !p.hasPermission("blixcorn.admin")) { p.sendMessage(msg("language.no-permission", "&cNo permission.")); return; }
        Material mat = Material.valueOf(plugin.getConfig().getString("amethyst-tool.material", "AMETHYST_SHARD").toUpperCase(Locale.ROOT));
        ItemStack tool = named(mat, plugin.getConfig().getString("amethyst-tool.name", "&dAmethyst Relic"), plugin.getConfig().getStringList("amethyst-tool.lore").toArray(String[]::new));
        p.getInventory().addItem(tool); p.sendMessage(color("&dAmethyst item received."));
    }

    private void refreshPlayerDisplays() {
        long idleLimit = plugin.getConfig().getLong("afk.auto-after-seconds", 0) * 1000L;
        long now = System.currentTimeMillis();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (idleLimit > 0 && !afk.contains(p.getUniqueId()) && now - lastMove.getOrDefault(p.getUniqueId(), now) >= idleLimit) {
                afk.add(p.getUniqueId()); Bukkit.broadcastMessage(color(plugin.getConfig().getString("afk.afk-message", "&e{player} is now AFK.").replace("{player}", p.getName())));
            }
            updateTab(p); updateBoard(p);
        }
    }
    private void updateTab(Player p) {
        p.setPlayerListHeaderFooter(color(plugin.getConfig().getString("scoreboard.tab-header", "&6&lBLIXCORN SMP\n&7Welcome, &f{player}").replace("{player}", p.getName())), color(plugin.getConfig().getString("scoreboard.tab-footer", "&eOnline: &f{online} &8| &6Balance: &f{balance}").replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size())).replace("{balance}", plugin.formatMoney(plugin.getBalance(p)))));
    }
    private void updateBoard(Player p) {
        if (!scoreboardVisible.getOrDefault(p.getUniqueId(), true)) { p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); return; }
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = board.registerNewObjective("blixcorn", "dummy", color(plugin.getConfig().getString("scoreboard.title", "&6&lBLIXCORN SMP")));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        List<String> lines = plugin.getConfig().getStringList("scoreboard.lines"); if (lines.isEmpty()) lines = List.of("&7&m----------------", "&fPlayer: &e{player}", "&fMoney: &6{balance}", "&fShards: &d{shards}", "&fOnline: &a{online}", "&7&m----------------");
        int score = lines.size();
        for (String line : lines) {
            String parsed = line.replace("{player}", p.getName()).replace("{balance}", plugin.formatMoney(plugin.getBalance(p))).replace("{shards}", String.valueOf(data.getLong("shards." + p.getUniqueId()))).replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()));
            String unique = color(parsed) + ChatColor.values()[score % ChatColor.values().length]; objective.getScore(unique).setScore(score--);
        }
        p.setScoreboard(board);
    }

    private void hookVault() {
        if (Bukkit.getPluginManager().getPlugin("Vault") == null) return;
        try {
            Class<?> economy = Class.forName("net.milkbowl.vault.economy.Economy");
            Object provider = Proxy.newProxyInstance(economy.getClassLoader(), new Class[]{economy}, (proxy, method, args) -> {
                String n = method.getName(); Object first = args == null || args.length == 0 ? null : args[0];
                if (n.equals("isEnabled")) return true;
                if (n.equals("getName")) return "BlixCornSMP";
                if (n.equals("hasBankSupport")) return false;
                if (n.equals("fractionalDigits")) return 2;
                if (n.equals("currencyNamePlural")) return plugin.getConfig().getString("economy.currency-name", "Coins");
                if (n.equals("currencyNameSingular")) return plugin.getConfig().getString("economy.currency-name", "Coin");
                if (n.equals("format")) return plugin.formatMoney(((Number) first).doubleValue()) + " " + plugin.getConfig().getString("economy.currency-name", "Coins");
                if (n.equals("getBalance")) return plugin.getBalance(resolveVaultPlayer(first));
                if (n.equals("has")) return plugin.getBalance(resolveVaultPlayer(first)) >= ((Number) args[1]).doubleValue();
                if (n.equals("withdrawPlayer") || n.equals("depositPlayer")) {
                    Player target = resolveVaultPlayer(first); double amount = ((Number) args[1]).doubleValue(); boolean deposit = n.equals("depositPlayer");
                    if (!Double.isFinite(amount) || amount < 0 || (!deposit && plugin.getBalance(target) < amount)) return vaultResponse(0, plugin.getBalance(target), false, "Insufficient funds or invalid amount");
                    plugin.setBalance(target.getUniqueId(), plugin.getBalance(target) + (deposit ? amount : -amount)); plugin.saveData();
                    return vaultResponse(amount, plugin.getBalance(target), true, null);
                }
                if (n.equals("hasAccount") || n.equals("createPlayerAccount") || n.equals("createAccount")) return true;
                if (n.equals("getBanks") || n.equals("getBanks")) return Collections.emptyList();
                if (n.equals("toString")) return "BlixCornSMP Vault Economy";
                Class<?> result = method.getReturnType();
                if (result == boolean.class) return false;
                if (result == int.class) return 0;
                if (result == double.class) return 0.0;
                return null;
            });
            Bukkit.getServicesManager().register((Class) economy, provider, plugin, org.bukkit.plugin.ServicePriority.Normal);
            plugin.getLogger().info("Vault economy bridge registered.");
        } catch (ReflectiveOperationException | LinkageError ex) { plugin.getLogger().warning("Vault found, but economy bridge could not register: " + ex.getMessage()); }
    }
    private Player resolveVaultPlayer(Object value) {
        if (value instanceof Player p) return p;
        if (value != null) { Player p = Bukkit.getPlayerExact(String.valueOf(value)); if (p != null) return p; }
        return Bukkit.getOnlinePlayers().stream().findFirst().orElseThrow(() -> new IllegalStateException("No online player available for Vault lookup"));
    }
    private Object vaultResponse(double amount, double balance, boolean success, String error) throws ReflectiveOperationException {
        Class<?> response = Class.forName("net.milkbowl.vault.economy.EconomyResponse");
        Class<?> type = Class.forName("net.milkbowl.vault.economy.EconomyResponse$ResponseType");
        Object responseType = Enum.valueOf((Class<Enum>) type, success ? "SUCCESS" : "FAILURE");
        return response.getConstructor(double.class, double.class, type, String.class).newInstance(amount, balance, responseType, error);
    }

    private void save() { try { if (!plugin.getDataFolder().exists()) plugin.getDataFolder().mkdirs(); data.save(file); } catch (IOException ex) { plugin.getLogger().severe("Unable to save systems.yml: " + ex.getMessage()); } }
    private OfflineTarget findTarget(String name) { Player online = Bukkit.getPlayerExact(name); if (online != null) return new OfflineTarget(online.getUniqueId(), online.getName()); for (org.bukkit.OfflinePlayer p : Bukkit.getOfflinePlayers()) if (p.getName() != null && p.getName().equalsIgnoreCase(name)) return new OfflineTarget(p.getUniqueId(), p.getName()); return null; }
    private String msg(String path, String fallback) { return color(plugin.getConfig().getString(path, fallback)); }
    private String color(String text) { return ChatColor.translateAlternateColorCodes('&', text == null ? "" : text); }
    private void playersOnly(CommandSender sender) { sender.sendMessage(msg("language.players-only", "&cPlayers only.")); }
    private ItemStack named(Material material, String name, String... lore) { ItemStack stack = new ItemStack(material); ItemMeta meta = stack.getItemMeta(); meta.setDisplayName(color(name)); if (lore.length > 0) meta.setLore(Arrays.stream(lore).map(this::color).toList()); stack.setItemMeta(meta); return stack; }
    private String pretty(String input) { String[] parts = input.toLowerCase(Locale.ROOT).split("_"); StringJoiner out = new StringJoiner(" "); for (String part : parts) out.add(part.substring(0, 1).toUpperCase(Locale.ROOT) + part.substring(1)); return out.toString(); }
    private record OfflineTarget(UUID uuid, String name) {}
    private static final class SellHolder implements InventoryHolder { private Inventory inv; private final Map<Material, Double> sellPrices = new HashMap<>(); @Override public Inventory getInventory() { return inv; } }
    private static final class SettingsHolder implements InventoryHolder { private Inventory inv; @Override public Inventory getInventory() { return inv; } }
}
