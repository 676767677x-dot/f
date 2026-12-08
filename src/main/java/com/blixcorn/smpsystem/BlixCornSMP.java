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
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public final class BlixCornSMP extends JavaPlugin {
    private final Map<UUID, Map<String, Location>> homes = new HashMap<>();
    private final Map<UUID, Double> balances = new ConcurrentHashMap<>();
    private final Map<UUID, TpaRequest> tpaRequests = new ConcurrentHashMap<>();
    private final YamlConfiguration systemData = new YamlConfiguration();
    private File dataFile;
    private MegaSystems megaSystems;

    @Override public void onEnable() {
        saveDefaultConfig(); dataFile = new File(getDataFolder(), "data.yml"); loadData();
        megaSystems = new MegaSystems(this);
        GuiManager gui = new GuiManager(this);
        AdminControlGui adminGui = new AdminControlGui(this);
        HomeCommand home = new HomeCommand(this, gui); EconomyCommand economy = new EconomyCommand(this); TpaCommand tpa = new TpaCommand(this);
        register("sethome", home); register("home", home); register("delhome", home); register("homes", home);
        register("shop", new ConfigurableShop(this)); register("shopadmin", new ShopAdminCommand(this)); register("balance", economy); register("pay", economy);
        register("tpa", tpa); register("tpahere", tpa); register("tpaccept", tpa); register("tpdeny", tpa);
        register("menu", gui); register("smpadmin", adminGui);
        for (String name : MegaSystems.COMMANDS) register(name, megaSystems);
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);
        getServer().getPluginManager().registerEvents(megaSystems, this);
        getServer().getPluginManager().registerEvents(gui, this);
        getServer().getPluginManager().registerEvents(adminGui, this);
        ConfigurableShop shop = (ConfigurableShop) getCommand("shop").getExecutor();
        getServer().getPluginManager().registerEvents(shop, this);
        megaSystems.start();
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try { new com.blixcorn.smpsystem.integrations.BlixPlaceholders(this).register(); getLogger().info("PlaceholderAPI expansion registered."); }
            catch (LinkageError ex) { getLogger().warning("PlaceholderAPI was detected but expansion could not be loaded."); }
        }
        getLogger().info("BlixCornSMP enabled — admin GUIs and SMP systems loaded.");
    }
    private void register(String name, org.bukkit.command.CommandExecutor executor) {
        if (getCommand(name) == null) { getLogger().warning("Missing command in plugin.yml: " + name); return; }
        getCommand(name).setExecutor(executor);
    }
    @Override public void onDisable() { if (megaSystems != null) megaSystems.stop(); saveData(); }
    public String getConfigString(String path) { return getConfig().getString(path, ""); }
    public double getBalance(Player player) { return getBalance(player.getUniqueId()); }
    public double getBalance(UUID id) { return balances.getOrDefault(id, getConfig().getDouble("economy.default-balance", 100.0)); }
    public Map<UUID, Double> getBalances() { return Collections.unmodifiableMap(balances); }
    public void setBalance(UUID id, double amount) { balances.put(id, Double.isFinite(amount) ? Math.max(0, amount) : 0); }
    public Map<String, Location> getHomes(UUID id) { return homes.computeIfAbsent(id, k -> new HashMap<>()); }
    public Map<UUID, TpaRequest> getTpaRequests() { return tpaRequests; }
    public YamlConfiguration getSystemData() { return megaSystems == null ? systemData : megaSystems.getData(); }
    public String message(String text) { String prefix = getConfigString("plugin-prefix"); return (text == null ? "" : text).replace('&', '§').replace("{prefix}", prefix.replace('&', '§')); }
    public String formatMoney(double amount) { return String.format(Locale.US, "%.2f", amount); }
    public void saveData() {
        if (!getDataFolder().exists() && !getDataFolder().mkdirs()) return;
        YamlConfiguration data = new YamlConfiguration();
        for (Map.Entry<UUID, Double> entry : balances.entrySet()) data.set("balances." + entry.getKey(), entry.getValue());
        for (Map.Entry<UUID, Map<String, Location>> entry : homes.entrySet()) for (Map.Entry<String, Location> home : entry.getValue().entrySet()) data.set("homes." + entry.getKey() + "." + home.getKey(), home.getValue());
        try { data.save(dataFile); } catch (IOException ex) { getLogger().severe("Could not save data.yml: " + ex.getMessage()); }
    }
    private void loadData() {
        if (!dataFile.exists()) return;
        YamlConfiguration data = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection bs = data.getConfigurationSection("balances");
        if (bs != null) for (String key : bs.getKeys(false)) try { balances.put(UUID.fromString(key), bs.getDouble(key)); } catch (IllegalArgumentException ex) { getLogger().warning("Invalid balance UUID: " + key); }
        ConfigurationSection hs = data.getConfigurationSection("homes");
        if (hs != null) for (String uuid : hs.getKeys(false)) try { UUID id = UUID.fromString(uuid); ConfigurationSection ps=hs.getConfigurationSection(uuid); if(ps==null) continue; Map<String,Location> map=homes.computeIfAbsent(id,k->new HashMap<>()); for(String name:ps.getKeys(false)){Location location=ps.getLocation(name);if(location!=null)map.put(name,location);} } catch(IllegalArgumentException ex){getLogger().warning("Invalid homes UUID: "+uuid);}
    }
    public record TpaRequest(UUID requester, UUID target, boolean here, long expiresAt) {}
}
