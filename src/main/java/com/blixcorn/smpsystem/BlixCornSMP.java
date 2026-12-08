package com.blixcorn.smpsystem;

import com.blixcorn.smpsystem.commands.*;
import com.blixcorn.smpsystem.listeners.ShopListener;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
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

        getCommand("sethome").setExecutor(new HomeCommand(this));
        getCommand("home").setExecutor(new HomeCommand(this));
        getCommand("delhome").setExecutor(new HomeCommand(this));
        getCommand("homes").setExecutor(new HomeCommand(this));
        getCommand("shop").setExecutor(new ShopCommand(this));
        getCommand("balance").setExecutor(new EconomyCommand(this));
        getCommand("pay").setExecutor(new EconomyCommand(this));
        getCommand("tpa").setExecutor(new TpaCommand(this));
        getCommand("tpahere").setExecutor(new TpaCommand(this));
        getCommand("tpaccept").setExecutor(new TpaCommand(this));
        getCommand("tpdeny").setExecutor(new TpaCommand(this));
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);

        getLogger().info("BlixCornSMP enabled!");
    }

    @Override
    public void onDisable() {
        saveData();
        getLogger().info("BlixCornSMP disabled!");
    }

    public double getBalance(Player player) {
        return balances.getOrDefault(player.getUniqueId(), getConfig().getDouble("default-balance", 100.0));
    }

    public void setBalance(UUID id, double amount) {
        balances.put(id, Math.max(0, amount));
    }

    public Map<String, Location> getHomes(UUID id) {
        return homes.computeIfAbsent(id, k -> new HashMap<>());
    }

    public Map<UUID, TpaRequest> getTpaRequests() { return tpaRequests; }

    public String message(String text) {
        return text.replace('&', '§');
    }

    public String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public void saveData() {
        if (!getDataFolder().exists()) getDataFolder().mkdirs();
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) {
            data.set("balances." + entry.getKey(), entry.getValue());
        }
        for (Map.Entry<UUID, Map<String, Location>> entry : homes.entrySet()) {
            for (Map.Entry<String, Location> home : entry.getValue().entrySet()) {
                data.set("homes." + entry.getKey() + "." + home.getKey(), home.getValue());
            }
        }
        try { data.save(dataFile); } catch (IOException e) { getLogger().severe("Could not save data.yml"); }
    }

    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection balancesSection = data.getConfigurationSection("balances");
        if (balancesSection != null) {
            for (String key : balancesSection.getKeys(false)) balances.put(UUID.fromString(key), balancesSection.getDouble(key));
        }
        ConfigurationSection homesSection = data.getConfigurationSection("homes");
        if (homesSection != null) {
            for (String uuid : homesSection.getKeys(false)) {
                UUID id = UUID.fromString(uuid);
                ConfigurationSection playerHomes = homesSection.getConfigurationSection(uuid);
                Map<String, Location> map = homes.computeIfAbsent(id, k -> new HashMap<>());
                if (playerHomes != null) {
                    for (String name : playerHomes.getKeys(false)) {
                        Location location = playerHomes.getLocation(name);
                        if (location != null) map.put(name, location);
                    }
                }
            }
        }
    }

    public record TpaRequest(UUID requester, UUID target, boolean here, long expiresAt) {}
}
