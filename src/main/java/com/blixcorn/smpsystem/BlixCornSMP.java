package com.blixcorn.smpsystem;

import com.blixcorn.smpsystem.commands.*;
import com.blixcorn.smpsystem.gui.*;
import com.blixcorn.smpsystem.listeners.ShopListener;
import com.blixcorn.smpsystem.systems.MegaSystems;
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
    private YamlConfiguration systemData;
    private File dataFile;
    private MegaSystems megaSystems;

    @Override public void onEnable() {
        saveDefaultConfig();
        dataFile = new File(getDataFolder(), "data.yml");
        systemData = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "systems.yml"));
        loadData();
        GuiManager gui = new GuiManager(this);
        AdminControlGui adminGui = new AdminControlGui(this);
        ConfigurableShop configurableShop = new ConfigurableShop(this);
        megaSystems = new MegaSystems(this);
        register("sethome", new HomeCommand(this, gui)); register("home", new HomeCommand(this, gui));
        register("delhome", new HomeCommand(this, gui)); register("homes", new HomeCommand(this, gui));
        register("shop", configurableShop); register("shopadmin", new ShopAdminCommand(this));
        register("menu", gui); register("smpadmin", adminGui);
        register("balance", new EconomyCommand(this)); register("pay", new EconomyCommand(this));
        register("tpa", new TpaCommand(this)); register("tpahere", new TpaCommand(this));
        register("tpaccept", new TpaCommand(this)); register("tpdeny", new TpaCommand(this));
        for (String name : MegaSystems.COMMANDS) register(name, megaSystems);
        getServer().getPluginManager().registerEvents(gui, this);
        getServer().getPluginManager().registerEvents(adminGui, this);
        getServer().getPluginManager().registerEvents(configurableShop, this);
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);
        getServer().getPluginManager().registerEvents(megaSystems, this);
        megaSystems.start();
        getLogger().info("BlixCornSMP enabled.");
    }
    private void register(String name, org.bukkit.command.CommandExecutor executor) { if (getCommand(name) != null) getCommand(name).setExecutor(executor); }
    @Override public void onDisable() { if (megaSystems != null) megaSystems.stop(); saveData(); }
    public YamlConfiguration getSystemData() { return systemData; }
    public String getConfigString(String path) { return getConfig().getString(path, ""); }
    public double getBalance(Player player) { return getBalance(player.getUniqueId()); }
    public double getBalance(UUID id) { return balances.getOrDefault(id, getConfig().getDouble("economy.default-balance", getConfig().getDouble("default-balance", 100.0))); }
    public void setBalance(UUID id, double amount) { balances.put(id, Double.isFinite(amount) ? Math.max(0, amount) : 0); }
    public Map<String, Location> getHomes(UUID id) { return homes.computeIfAbsent(id, key -> new HashMap<>()); }
    public Map<UUID, TpaRequest> getTpaRequests() { return tpaRequests; }
    public String message(String text) { return (text == null ? "" : text).replace('&', '§'); }
    public String formatMoney(double amount) { return String.format(Locale.US, "%.2f", amount); }
    public void saveData() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) return;
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) data.set("balances." + entry.getKey(), entry.getValue());
        for (Map.Entry<UUID, Map<String, Location>> entry : homes.entrySet()) for (Map.Entry<String, Location> home : entry.getValue().entrySet()) data.set("homes."+entry.getKey()+"."+home.getKey(),home.getValue());
        try { data.save(dataFile); } catch (IOException ex) { getLogger().severe("Could not save data.yml: " + ex.getMessage()); }
    }
    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection bs=data.getConfigurationSection("balances"); if(bs!=null) for(String key:bs.getKeys(false)) try{balances.put(UUID.fromString(key),bs.getDouble(key));}catch(IllegalArgumentException ignored){}
        ConfigurationSection hs=data.getConfigurationSection("homes"); if(hs!=null) for(String uuid:hs.getKeys(false)) try{UUID id=UUID.fromString(uuid);ConfigurationSection ps=hs.getConfigurationSection(uuid);if(ps==null)continue;Map<String,Location> map=homes.computeIfAbsent(id,k->new HashMap<>());for(String name:ps.getKeys(false)){Location loc=ps.getLocation(name);if(loc!=null)map.put(name,loc);}}catch(IllegalArgumentException ignored){}
    }
    public record TpaRequest(UUID requester, UUID target, boolean here, long expiresAt) {}
}
