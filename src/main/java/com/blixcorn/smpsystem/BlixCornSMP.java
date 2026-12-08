package com.blixcorn.smpsystem;

import com.blixcorn.smpsystem.commands.*;
import com.blixcorn.smpsystem.listeners.ShopListener;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class BlixCornSMP extends JavaPlugin {
    private final Map<UUID, Map<String, Location>> homes = new HashMap<>();
    private final Map<UUID, Double> balances = new ConcurrentHashMap<>();
    private final Map<UUID, TpaRequest> tpaRequests = new ConcurrentHashMap<>();
    private File dataFile;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        loadData();

        HomeCommand home = new HomeCommand(this);
        EconomyCommand economy = new EconomyCommand(this);
        TpaCommand tpa = new TpaCommand(this);
        ShopListener shopListener = new ShopListener(this);
        register("sethome", home); register("home", home); register("delhome", home); register("homes", home);
        register("shop", new ShopCommand(this));
        register("balance", economy); register("pay", economy);
        register("tpa", tpa); register("tpahere", tpa); register("tpaccept", tpa); register("tpdeny", tpa);
        SystemCommand systems = new SystemCommand(this);
        for (String command : SystemCommand.COMMANDS) register(command, systems);
        getServer().getPluginManager().registerEvents(shopListener, this);
        getServer().getPluginManager().registerEvents(systems, this);
        getLogger().info("BlixCornSMP enabled — SMP systems loaded.");
    }

    private void register(String name, org.bukkit.command.CommandExecutor executor) {
        if (getCommand(name) == null) {
            getLogger().severe("Command /" + name + " is missing from plugin.yml");
            return;
        }
        getCommand(name).setExecutor(executor);
    }

    @Override public void onDisable() { saveData(); }

    public double getBalance(Player player) {
        return balances.getOrDefault(player.getUniqueId(), getConfig().getDouble("default-balance", 100.0));
    }
    public void setBalance(UUID id, double amount) { balances.put(id, Math.max(0, amount)); }
    public Map<String, Location> getHomes(UUID id) { return homes.computeIfAbsent(id, k -> new HashMap<>()); }
    public Map<UUID, TpaRequest> getTpaRequests() { return tpaRequests; }
    public String message(String text) { return text.replace('&', '§'); }
    public String formatMoney(double amount) { return String.format(Locale.US, "%.2f", amount); }

    public void saveData() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) {
            getLogger().severe("Could not create plugin data directory.");
            return;
        }
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) data.set("balances." + entry.getKey(), entry.getValue());
        for (Map.Entry<UUID, Map<String, Location>> entry : homes.entrySet()) {
            for (Map.Entry<String, Location> home : entry.getValue().entrySet()) data.set("homes." + entry.getKey() + "." + home.getKey(), home.getValue());
        }
        try { data.save(dataFile); } catch (IOException e) { getLogger().severe("Could not save data.yml: " + e.getMessage()); }
    }

    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection balancesSection = data.getConfigurationSection("balances");
        if (balancesSection != null) {
            for (String key : balancesSection.getKeys(false)) {
                try { balances.put(UUID.fromString(key), balancesSection.getDouble(key)); }
                catch (IllegalArgumentException ex) { getLogger().warning("Skipping invalid balance UUID: " + key); }
            }
        }
        ConfigurationSection homesSection = data.getConfigurationSection("homes");
        if (homesSection != null) {
            for (String uuid : homesSection.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(uuid);
                    ConfigurationSection playerHomes = homesSection.getConfigurationSection(uuid);
                    if (playerHomes == null) continue;
                    Map<String, Location> map = homes.computeIfAbsent(id, k -> new HashMap<>());
                    for (String name : playerHomes.getKeys(false)) {
                        Location location = playerHomes.getLocation(name);
                        if (location != null) map.put(name, location);
                    }
                } catch (IllegalArgumentException ex) { getLogger().warning("Skipping invalid homes UUID: " + uuid); }
            }
        }
    }

    public record TpaRequest(UUID requester, UUID target, boolean here, long expiresAt) {}
}
