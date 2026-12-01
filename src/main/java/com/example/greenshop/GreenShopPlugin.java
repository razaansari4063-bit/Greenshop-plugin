package com.example.greenshop;

import com.sun.net.httpserver.HttpServer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.*;

public class GreenShopPlugin extends JavaPlugin {

    private final Map<UUID, Double> balances = new HashMap<>();
    private HttpServer webServer;

    private final Set<Material> ores = EnumSet.of(
            Material.COAL, Material.RAW_IRON, Material.IRON_INGOT,
            Material.RAW_GOLD, Material.GOLD_INGOT, Material.DIAMOND,
            Material.EMERALD, Material.NETHERITE_INGOT, Material.REDSTONE, Material.LAPIS_LAZULI
    );

    private final Set<Material> farmingItems = EnumSet.of(
            Material.SUGAR_CANE, Material.BAMBOO, Material.WHEAT,
            Material.CARROT, Material.POTATO, Material.BEETROOT,
            Material.MELON_SLICE, Material.PUMPKIN
    );

    private final Set<Material> combatItems = EnumSet.of(
            Material.DIAMOND_SWORD, Material.NETHERITE_SWORD, Material.BOW, Material.CROSSBOW,
            Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS, Material.DIAMOND_BOOTS,
            Material.NETHERITE_HELMET, Material.NETHERITE_CHESTPLATE, Material.NETHERITE_LEGGINGS, Material.NETHERITE_BOOTS,
            Material.TOTEM_OF_UNDYING, Material.SHIELD
    );

    @Override
    public void onEnable() {
        startWebBridge();
        getLogger().info("GreenShopPlugin enabled! Web bridge running on port 8080.");
    }

    @Override
    public void onDisable() {
        if (webServer != null) {
            webServer.stop(0);
        }
    }

    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 500.0);
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, amount);
    }

    public boolean canBuy(Material mat) {
        if (ores.contains(mat) || farmingItems.contains(mat)) return false;
        if (combatItems.contains(mat)) return true;
        return mat.isBlock() && !mat.name().contains("_ORE");
    }

    public boolean canSell(Material mat) {
        if (combatItems.contains(mat)) return false;
        if (ores.contains(mat) || farmingItems.contains(mat)) return true;
        return mat.isBlock() && !mat.name().contains("_ORE");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("money") && sender instanceof Player player) {
            double bal = getBalance(player.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "Your Balance: $" + String.format("%.2f", bal));
            return true;
        }
        return false;
    }

    private void startWebBridge() {
        try {
            webServer = HttpServer.create(new InetSocketAddress(8080), 0);
            webServer.createContext("/api/transaction", exchange -> {
                Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
                String playerName = params.get("player");
                String action = params.get("action");
                String itemName = params.get("item");
                int amount = Integer.parseInt(params.getOrDefault("amount", "1"));
                double price = Double.parseDouble(params.getOrDefault("price", "10"));

                String response = processWebTransaction(playerName, action, itemName, amount, price);

                exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
                exchange.sendResponseHeaders(200, response.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            });
            webServer.setExecutor(null);
            webServer.start();
        } catch (IOException e) {
            getLogger().severe("Failed to start web bridge: " + e.getMessage());
        }
    }

    private String processWebTransaction(String playerName, String action, String itemName, int amount, double unitPrice) {
        Player player = Bukkit.getPlayerExact(playerName);
        if (player == null) return "{\"status\":\"error\",\"message\":\"Player must be online\"}";

        Material mat = Material.matchMaterial(itemName);
        if (mat == null) return "{\"status\":\"error\",\"message\":\"Invalid item\"}";

        double totalCost = unitPrice * amount;
        double currentBal = getBalance(player.getUniqueId());

        if ("buy".equalsIgnoreCase(action)) {
            if (!canBuy(mat)) return "{\"status\":\"error\",\"message\":\"This item cannot be bought\"}";
            if (currentBal < totalCost) return "{\"status\":\"error\",\"message\":\"Insufficient funds\"}";

            Bukkit.getScheduler().runTask(this, () -> {
                setBalance(player.getUniqueId(), currentBal - totalCost);
                player.getInventory().addItem(new ItemStack(mat, amount));
                player.sendMessage(ChatColor.GREEN + "Bought " + amount + "x " + mat.name() + " for $" + totalCost);
            });
            return "{\"status\":\"success\",\"newBalance\":" + (currentBal - totalCost) + "}";

        } else if ("sell".equalsIgnoreCase(action)) {
            if (!canSell(mat)) return "{\"status\":\"error\",\"message\":\"This item cannot be sold\"}";

            ItemStack target = new ItemStack(mat, amount);
            if (!player.getInventory().containsAtLeast(target, amount)) {
                return "{\"status\":\"error\",\"message\":\"Not enough items in inventory\"}";
            }

            Bukkit.getScheduler().runTask(this, () -> {
                player.getInventory().removeItem(target);
                setBalance(player.getUniqueId(), currentBal + totalCost);
                player.sendMessage(ChatColor.GREEN + "Sold " + amount + "x " + mat.name() + " for $" + totalCost);
            });
            return "{\"status\":\"success\",\"newBalance\":" + (currentBal + totalCost) + "}";
        }

        return "{\"status\":\"error\",\"message\":\"Invalid action\"}";
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null) return result;
        for (String param : query.split("&")) {
            String[] entry = param.split("=");
            if (entry.length > 1) result.put(entry[0], entry[1]);
        }
        return result;
    }
                  }
