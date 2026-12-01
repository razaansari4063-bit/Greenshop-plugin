package com.example.greenshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.*;

public class GreenShopPlugin extends JavaPlugin implements Listener {

    private final Map<UUID, Double> balances = new HashMap<>();

    private final Set<Material> ores = EnumSet.of(
            Material.COAL, Material.RAW_IRON, Material.IRON_INGOT,
            Material.RAW_GOLD, Material.GOLD_INGOT, Material.DIAMOND,
            Material.EMERALD, Material.NETHERITE_INGOT, Material.REDSTONE, Material.LAPIS_LAZULI
    );

    private final Set<Material> farmingItems = EnumSet.of(
            Material.SUGAR_CANE, Material.BAMBOO, Material.WHEAT,
            Material.CARROT, Material.POTATO, Material.BEETROOT
    );

    private final Set<Material> combatItems = EnumSet.of(
            Material.DIAMOND_SWORD, Material.NETHERITE_SWORD, Material.BOW,
            Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.TOTEM_OF_UNDYING
    );

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("GreenShop GUI Plugin enabled!");
    }

    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 500.0);
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, amount);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player) {
            if (command.getName().equalsIgnoreCase("money")) {
                double bal = getBalance(player.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "Your Balance: $" + String.format("%.2f", bal));
                return true;
            } else if (command.getName().equalsIgnoreCase("shop")) {
                openShopGUI(player);
                return true;
            }
        }
        return false;
    }

    private void openShopGUI(Player player) {
        Inventory shop = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Green Shop");

        shop.setItem(0, createShopItem(Material.STONE, "Stone (Buy/Sell)", 20, 10));
        shop.setItem(1, createShopItem(Material.DIAMOND, "Diamond (Sell Only)", 0, 150));
        shop.setItem(2, createShopItem(Material.SUGAR_CANE, "Sugarcane (Sell Only)", 0, 40));
        shop.setItem(3, createShopItem(Material.TOTEM_OF_UNDYING, "Totem (Buy Only)", 300, 0));

        player.openInventory(shop);
    }

    private ItemStack createShopItem(Material mat, String name, double buyPrice, double sellPrice) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.GREEN + name);
            List<String> lore = new ArrayList<>();
            if (buyPrice > 0) lore.add(ChatColor.YELLOW + "Buy Price: $" + buyPrice);
            if (sellPrice > 0) lore.add(ChatColor.AQUA + "Sell Price: $" + sellPrice);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!event.getView().getTitle().equals(ChatColor.GREEN + "Green Shop")) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getItemMeta() == null) return;

        Material mat = clicked.getType();
        UUID uuid = player.getUniqueId();
        double currentBal = getBalance(uuid);

        // Simple click logic: Left click to Buy, Right click to Sell (if allowed)
        if (event.isLeftClick()) {
            double price = getBuyPrice(mat);
            if (price <= 0) {
                player.sendMessage(ChatColor.RED + "This item cannot be bought!");
                return;
            }
            if (currentBal < price) {
                player.sendMessage(ChatColor.RED + "Insufficient funds!");
                return;
            }
            setBalance(uuid, currentBal - price);
            player.getInventory().addItem(new ItemStack(mat, 1));
            player.sendMessage(ChatColor.GREEN + "Bought 1x " + mat.name() + " for $" + price);
            player.sendMessage(ChatColor.GREEN + "Balance: $" + getBalance(uuid));
        } else if (event.isRightClick()) {
            double price = getSellPrice(mat);
            if (price <= 0) {
                player.sendMessage(ChatColor.RED + "This item cannot be sold!");
                return;
            }
            ItemStack target = new ItemStack(mat, 1);
            if (!player.getInventory().containsAtLeast(target, 1)) {
                player.sendMessage(ChatColor.RED + "You don't have this item in your inventory!");
                return;
            }
            player.getInventory().removeItem(target);
            setBalance(uuid, currentBal + price);
            player.sendMessage(ChatColor.GREEN + "Sold 1x " + mat.name() + " for $" + price);
            player.sendMessage(ChatColor.GREEN + "Balance: $" + getBalance(uuid));
        }
    }

    private double getBuyPrice(Material mat) {
        if (combatItems.contains(mat)) return 300.0;
        if (mat.isBlock() && !ores.contains(mat) && !mat.name().contains("_ORE")) return 20.0;
        return 0.0; // Ores and Farming cannot be bought
    }

    private double getSellPrice(Material mat) {
        if (combatItems.contains(mat)) return 0.0; // Combat cannot be sold
        if (ores.contains(mat) || mat.name().contains("_ORE")) return 150.0;
        if (farmingItems.contains(mat)) return 40.0;
        if (mat.isBlock()) return 10.0;
        return 0.0;
    }
}
