package com.blixcorn.smpsystem;

import com.blixcorn.smpsystem.commands.*;
import com.blixcorn.smpsystem.gui.AdminControlGui;
import com.blixcorn.smpsystem.gui.ConfigurableShop;
import com.blixcorn.smpsystem.gui.GuiManager;
import com.blixcorn.smpsystem.listeners.ShopListener;
import com.blixcorn.smpsystem.systems.MegaSystems;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class BlixCornSMP extends JavaPlugin implements Listener {
    private final Map<UUID, Map<String, Location>> homes = new HashMap<>();
    private final Map<UUID, Double> balances = new ConcurrentHashMap<>();
    private final Map<UUID, TpaRequest> tpaRequests = new ConcurrentHashMap<>();
    private YamlConfiguration systemData = new YamlConfiguration();
    private File dataFile;
    private MegaSystems megaSystems;

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        loadData();
        systemData = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "systems.yml"));
        megaSystems = new MegaSystems(this);
        GuiManager gui = new GuiManager(this);
        AdminControlGui adminGui = new AdminControlGui(this);
        HomeCommand home = new HomeCommand(this, gui);
        EconomyCommand economy = new EconomyCommand(this);
        TpaCommand tpa = new TpaCommand(this);

        register("sethome", home); register("home", home); register("delhome", home); register("homes", home);
        register("shop", new ConfigurableShop(this)); register("shopadmin", new ShopAdminCommand(this));
        register("balance", economy); register("pay", economy);
        register("tpa", tpa); register("tpahere", tpa); register("tpaccept", tpa); register("tpdeny", tpa);
        register("menu", gui); register("smpadmin", adminGui);
        for (String name : MegaSystems.COMMANDS) register(name, megaSystems);

        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);
        getServer().getPluginManager().registerEvents(megaSystems, this);
        getServer().getPluginManager().registerEvents(gui, this);
        getServer().getPluginManager().registerEvents(adminGui, this);
        if (getCommand("shop") != null && getCommand("shop").getExecutor() instanceof ConfigurableShop shop) getServer().getPluginManager().registerEvents(shop, this);
        megaSystems.start();
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI") && getConfig().getBoolean("placeholders.enabled", true)) {
            try { new com.blixcorn.smpsystem.integrations.BlixPlaceholders(this).register(); }
            catch (LinkageError ex) { getLogger().warning("PlaceholderAPI expansion could not be registered: " + ex.getMessage()); }
        }
        getLogger().info("BlixCornSMP enabled.");
    }

    private void register(String name, org.bukkit.command.CommandExecutor executor) {
        if (getCommand(name) == null) { getLogger().warning("Missing command in plugin.yml: " + name); return; }
        getCommand(name).setExecutor(executor);
    }
    @Override public void onDisable() { if (megaSystems != null) megaSystems.stop(); saveData(); }
    public String getConfigString(String path) { return getConfig().getString(path, ""); }
    public double getBalance(Player player) { return getBalance(player.getUniqueId()); }
    public double getBalance(UUID id) { return balances.getOrDefault(id, getConfig().getDouble("economy.default-balance", getConfig().getDouble("default-balance", 100.0))); }
    public Map<UUID, Double> getBalances() { return Collections.unmodifiableMap(balances); }
    public void setBalance(UUID id, double amount) { balances.put(id, Double.isFinite(amount) ? Math.max(0, amount) : 0); }
    public Map<String, Location> getHomes(UUID id) { return homes.computeIfAbsent(id, key -> new HashMap<>()); }
    public Map<UUID, TpaRequest> getTpaRequests() { return tpaRequests; }
    public YamlConfiguration getSystemData() { return systemData; }
    public String message(String text) { String prefix = getConfigString("plugin-prefix"); return (text == null ? "" : text).replace('&', '§').replace("{prefix}", prefix.replace('&', '§')); }
    public String formatMoney(double amount) { return String.format(Locale.US, "%.2f", amount); }

    public void saveData() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) { getLogger().severe("Could not create plugin data folder."); return; }
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) data.set("balances." + entry.getKey(), entry.getValue());
        for (Map.Entry<UUID, Map<String, Location>> entry : homes.entrySet()) for (Map.Entry<String, Location> home : entry.getValue().entrySet()) data.set("homes." + entry.getKey() + "." + home.getKey(), home.getValue());
        try { data.save(dataFile); } catch (IOException ex) { getLogger().severe("Could not save data.yml: " + ex.getMessage()); }
    }

    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection balanceSection = data.getConfigurationSection("balances");
        if (balanceSection != null) for (String key : balanceSection.getKeys(false)) try { balances.put(UUID.fromString(key), balanceSection.getDouble(key)); } catch (IllegalArgumentException ex) { getLogger().warning("Skipping invalid balance UUID: " + key); }
        ConfigurationSection homesSection = data.getConfigurationSection("homes");
        if (homesSection != null) for (String uuid : homesSection.getKeys(false)) try {
            UUID id = UUID.fromString(uuid); ConfigurationSection playerHomes = homesSection.getConfigurationSection(uuid); if (playerHomes == null) continue;
            Map<String, Location> playerMap = homes.computeIfAbsent(id, key -> new HashMap<>());
            for (String name : playerHomes.getKeys(false)) { Location location = playerHomes.getLocation(name); if (location != null) playerMap.put(name, location); }
        } catch (IllegalArgumentException ex) { getLogger().warning("Skipping invalid homes UUID: " + uuid); }
    }
    public record TpaRequest(UUID requester, UUID target, boolean here, long expiresAt) {}
}
