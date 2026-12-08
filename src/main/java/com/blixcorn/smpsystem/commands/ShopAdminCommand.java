package com.blixcorn.smpsystem.commands;

import com.blixcorn.smpsystem.BlixCornSMP;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.*;

/** Live in-game management of the configurable shop catalogue. */
public final class ShopAdminCommand implements CommandExecutor, TabExecutor {
    private final BlixCornSMP plugin;

    public ShopAdminCommand(BlixCornSMP plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("blixcorn.shop.admin") && !sender.hasPermission("blixcorn.admin") && !sender.isOp()) {
            sender.sendMessage(plugin.message("&cYou do not have permission to manage the shop."));
            return true;
        }

        if (args.length == 0) {
            help(sender);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadConfig();
                sender.sendMessage(plugin.message("&aShop configuration reloaded."));
            }
            case "list" -> {
                List<Map<?, ?>> items = plugin.getConfig().getMapList("shop.items");
                if (items.isEmpty()) { sender.sendMessage(plugin.message("&7The shop is empty.")); return true; }
                sender.sendMessage(plugin.message("&6&lSHOP ITEMS &8(&e" + items.size() + "&8)"));
                for (Map<?, ?> item : items) {
                    sender.sendMessage(plugin.message("&7- &f" + item.get("material") + " &8| &aBuy: &e" + item.get("buy") + " &8| &cSell: &e" + item.get("sell") + " &8| &7Amount: &f" + item.getOrDefault("amount", 1)));
                }
            }
            case "add" -> {
                if (args.length < 5) { sender.sendMessage(plugin.message("&cUsage: /shopadmin add <MATERIAL> <buy> <sell> [amount] [category] [name]")); return true; }
                Material material = parseMaterial(args[1], sender);
                if (material == null) return true;
                Double buy = parseDouble(args[2], "buy", sender); if (buy == null) return true;
                Double sell = parseDouble(args[3], "sell", sender); if (sell == null) return true;
                int amount = args.length >= 5 ? parseAmount(args[4], sender) : 1;
                if (amount < 1) return true;
                String category = args.length >= 6 ? args[5] : "General";
                String name = args.length >= 7 ? join(args, 6) : pretty(material.name());

                List<Map<?, ?>> items = new ArrayList<>(plugin.getConfig().getMapList("shop.items"));
                for (Map<?, ?> item : items) {
                    if (String.valueOf(item.get("material")).equalsIgnoreCase(material.name())) {
                        sender.sendMessage(plugin.message("&cThat material already exists. Use /shopadmin setprice or remove it first."));
                        return true;
                    }
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("material", material.name()); row.put("category", category); row.put("name", "&f" + name);
                row.put("buy", buy); row.put("sell", sell); row.put("amount", amount);
                items.add(row);
                plugin.getConfig().set("shop.items", items);
                save(sender, "&aAdded &f" + material.name() + " &ato the shop.");
            }
            case "remove", "delete" -> {
                if (args.length != 2) { sender.sendMessage(plugin.message("&cUsage: /shopadmin remove <MATERIAL>")); return true; }
                Material material = parseMaterial(args[1], sender); if (material == null) return true;
                List<Map<?, ?>> items = new ArrayList<>(plugin.getConfig().getMapList("shop.items"));
                boolean removed = items.removeIf(item -> String.valueOf(item.get("material")).equalsIgnoreCase(material.name()));
                if (!removed) { sender.sendMessage(plugin.message("&cThat item is not in the shop.")); return true; }
                plugin.getConfig().set("shop.items", items);
                save(sender, "&aRemoved &f" + material.name() + " &afrom the shop.");
            }
            case "setprice", "price" -> {
                if (args.length != 4) { sender.sendMessage(plugin.message("&cUsage: /shopadmin setprice <MATERIAL> <buy> <sell>")); return true; }
                Material material = parseMaterial(args[1], sender); if (material == null) return true;
                Double buy = parseDouble(args[2], "buy", sender); if (buy == null) return true;
                Double sell = parseDouble(args[3], "sell", sender); if (sell == null) return true;
                Map<String, Object> row = findItem(material);
                if (row == null) { sender.sendMessage(plugin.message("&cThat item is not in the shop.")); return true; }
                row.put("buy", buy); row.put("sell", sell);
                writeItems(sender, "&aUpdated &f" + material.name() + " &a— Buy: &e" + buy + " &aSell: &e" + sell);
            }
            case "setamount", "amount" -> {
                if (args.length != 3) { sender.sendMessage(plugin.message("&cUsage: /shopadmin setamount <MATERIAL> <amount>")); return true; }
                Material material = parseMaterial(args[1], sender); if (material == null) return true;
                int amount = parseAmount(args[2], sender); if (amount < 1) return true;
                Map<String, Object> row = findItem(material);
                if (row == null) { sender.sendMessage(plugin.message("&cThat item is not in the shop.")); return true; }
                row.put("amount", amount);
                writeItems(sender, "&aUpdated &f" + material.name() + " &aamount to &e" + amount);
            }
            case "setname", "name" -> {
                if (args.length < 3) { sender.sendMessage(plugin.message("&cUsage: /shopadmin setname <MATERIAL> <name>")); return true; }
                Material material = parseMaterial(args[1], sender); if (material == null) return true;
                Map<String, Object> row = findItem(material);
                if (row == null) { sender.sendMessage(plugin.message("&cThat item is not in the shop.")); return true; }
                row.put("name", "&f" + join(args, 2));
                writeItems(sender, "&aUpdated the display name for &f" + material.name());
            }
            case "enablebuy" -> toggle(sender, "shop.buy-left-click", true);
            case "disablebuy" -> toggle(sender, "shop.buy-left-click", false);
            case "enablesell" -> toggle(sender, "shop.sell-right-click", true);
            case "disablesell" -> toggle(sender, "shop.sell-right-click", false);
            default -> help(sender);
        }
        return true;
    }

    private Map<String, Object> findItem(Material material) {
        List<Map<?, ?>> items = plugin.getConfig().getMapList("shop.items");
        for (Map<?, ?> item : items) {
            if (String.valueOf(item.get("material")).equalsIgnoreCase(material.name()) && item instanceof Map) {
                // MapList values are mutable in the Bukkit configuration implementation.
                @SuppressWarnings("unchecked") Map<String, Object> mutable = (Map<String, Object>) item;
                return mutable;
            }
        }
        return null;
    }

    private void writeItems(CommandSender sender, String success) {
        save(sender, success);
    }

    private void toggle(CommandSender sender, String path, boolean value) {
        plugin.getConfig().set(path, value);
        save(sender, (value ? "&aEnabled" : "&cDisabled") + " &f" + path);
    }

    private void save(CommandSender sender, String success) {
        try {
            plugin.saveConfig();
            sender.sendMessage(plugin.message(success));
        } catch (RuntimeException ex) {
            sender.sendMessage(plugin.message("&cCould not save config.yml: " + ex.getMessage()));
        }
    }

    private void help(CommandSender sender) {
        sender.sendMessage(plugin.message("&6&lSHOP ADMIN COMMANDS"));
        sender.sendMessage(plugin.message("&e/shopadmin list"));
        sender.sendMessage(plugin.message("&e/shopadmin add <MATERIAL> <buy> <sell> [amount] [category] [name]"));
        sender.sendMessage(plugin.message("&e/shopadmin remove <MATERIAL>"));
        sender.sendMessage(plugin.message("&e/shopadmin setprice <MATERIAL> <buy> <sell>"));
        sender.sendMessage(plugin.message("&e/shopadmin setamount <MATERIAL> <amount>"));
        sender.sendMessage(plugin.message("&e/shopadmin setname <MATERIAL> <name>"));
        sender.sendMessage(plugin.message("&e/shopadmin enablebuy|disablebuy|enablesell|disablesell"));
        sender.sendMessage(plugin.message("&e/shopadmin reload"));
    }

    private Material parseMaterial(String name, CommandSender sender) {
        try { return Material.valueOf(name.toUpperCase(Locale.ROOT)); }
        catch (IllegalArgumentException ex) { sender.sendMessage(plugin.message("&cUnknown material: &f" + name)); return null; }
    }

    private Double parseDouble(String value, String label, CommandSender sender) {
        try {
            double parsed = Double.parseDouble(value);
            if (!Double.isFinite(parsed) || parsed < 0) throw new NumberFormatException();
            return parsed;
        } catch (NumberFormatException ex) { sender.sendMessage(plugin.message("&cInvalid " + label + " price: &f" + value)); return null; }
    }

    private int parseAmount(String value, CommandSender sender) {
        try {
            int amount = Integer.parseInt(value);
            if (amount < 1 || amount > 64) throw new NumberFormatException();
            return amount;
        } catch (NumberFormatException ex) { sender.sendMessage(plugin.message("&cAmount must be between 1 and 64.")); return 0; }
    }

    private String join(String[] args, int start) {
        return String.join(" ", Arrays.copyOfRange(args, start, args.length));
    }

    private String pretty(String name) {
        String[] parts = name.toLowerCase(Locale.ROOT).split("_");
        StringJoiner joiner = new StringJoiner(" ");
        for (String part : parts) if (!part.isEmpty()) joiner.add(Character.toUpperCase(part.charAt(0)) + part.substring(1));
        return joiner.toString();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return filter(List.of("list", "add", "remove", "setprice", "setamount", "setname", "enablebuy", "disablebuy", "enablesell", "disablesell", "reload"), args[0]);
        if (args.length == 2 && List.of("remove", "setprice", "setamount", "setname", "add").contains(args[0].toLowerCase(Locale.ROOT))) {
            List<String> names = new ArrayList<>();
            for (Material material : Material.values()) if (material.isItem()) names.add(material.name().toLowerCase(Locale.ROOT));
            return filter(names, args[1]).stream().limit(100).toList();
        }
        return List.of();
    }

    private List<String> filter(List<String> values, String partial) {
        String lower = partial.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<>();
        for (String value : values) if (value.toLowerCase(Locale.ROOT).startsWith(lower)) result.add(value);
        return result;
    }
}
