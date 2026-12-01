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

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("GreenShop Expanded GUI Plugin enabled!");
    }

    public double getBalance(UUID uuid) {
        return balances.getOrDefault(uuid, 2000000.0); // Starting balance $2M taaki combat items test kar sako
    }

    public void setBalance(UUID uuid, double amount) {
        balances.put(uuid, amount);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player player) {
            if (command.getName().equalsIgnoreCase("money")) {
                double bal = getBalance(player.getUniqueId());
                player.sendMessage(ChatColor.GREEN + "Your Balance: $" + String.format("%,.2f", bal));
                return true;
            } else if (command.getName().equalsIgnoreCase("shop")) {
                openMainShopMenu(player);
                return true;
            }
        }
        return false;
    }

    // Main Categories Menu
    private void openMainShopMenu(Player player) {
        Inventory menu = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Green Shop - Categories");

        menu.setItem(2, createGuiItem(Material.STONE, ChatColor.GREEN + "Blocks Shop", "Buy & Sell all non-ore blocks"));
        menu.setItem(3, createGuiItem(Material.DIAMOND_ORE, ChatColor.GREEN + "Ores Shop", "Sell only all types of ores"));
        menu.setItem(5, createGuiItem(Material.SUGAR_CANE, ChatColor.GREEN + "Farming Shop", "Buy & Sell crops, bamboo, sugarcane"));
        menu.setItem(6, createGuiItem(Material.NETHERITE_SWORD, ChatColor.GREEN + "Combat Shop", "Buy-only armor, tools, weapons, totems ($1M)"));

        player.openInventory(menu);
    }

    private ItemStack createGuiItem(Material mat, String name, String desc) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(Collections.singletonList(ChatColor.YELLOW + desc));
            item.setItemMeta(meta);
        }
        return item;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        if (!title.startsWith(ChatColor.GREEN)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getItemMeta() == null) return;

        UUID uuid = player.getUniqueId();
        double currentBal = getBalance(uuid);
        Material mat = clicked.getType();

        if (title.equals(ChatColor.GREEN + "Green Shop - Categories")) {
            if (mat == Material.STONE) openBlocksMenu(player);
            else if (mat == Material.DIAMOND_ORE) openOresMenu(player);
            else if (mat == Material.SUGAR_CANE) openFarmingMenu(player);
            else if (mat == Material.NETHERITE_SWORD) openCombatMenu(player);
            return;
        }

        // Inside Sub-Menus: Left Click to Buy, Right Click to Sell
        double buyPrice = getBuyPrice(mat);
        double sellPrice = getSellPrice(mat);

        if (event.isLeftClick()) {
            if (buyPrice <= 0) {
                player.sendMessage(ChatColor.RED + "This item cannot be bought!");
                return;
            }
            if (currentBal < buyPrice) {
                player.sendMessage(ChatColor.RED + "Insufficient funds!");
                return;
            }
            setBalance(uuid, currentBal - buyPrice);
            player.getInventory().addItem(new ItemStack(mat, 1));
            player.sendMessage(ChatColor.GREEN + "Bought 1x " + mat.name() + " for $" + String.format("%,.2f", buyPrice));
            player.sendMessage(ChatColor.GREEN + "New Balance: $" + String.format("%,.2f", getBalance(uuid)));

        } else if (event.isRightClick()) {
            if (sellPrice <= 0) {
                player.sendMessage(ChatColor.RED + "This item cannot be sold!");
                return;
            }
            ItemStack target = new ItemStack(mat, 1);
            if (!player.getInventory().containsAtLeast(target, 1)) {
                player.sendMessage(ChatColor.RED + "You don't have this item in your inventory!");
                return;
            }
            player.getInventory().removeItem(target);
            setBalance(uuid, currentBal + sellPrice);
            player.sendMessage(ChatColor.GREEN + "Sold 1x " + mat.name() + " for $" + String.format("%,.2f", sellPrice));
            player.sendMessage(ChatColor.GREEN + "New Balance: $" + String.format("%,.2f", getBalance(uuid)));
        }
    }

    private void openBlocksMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Blocks (Buy/Sell)");
        inv.setItem(0, createShopItem(Material.STONE, 20, 10));
        inv.setItem(1, createShopItem(Material.OAK_LOG, 25, 12));
        inv.setItem(2, createShopItem(Material.DIRT, 10, 5));
        inv.setItem(3, createShopItem(Material.GLASS, 30, 15));
        player.openInventory(inv);
    }

    private void openOresMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Ores (Sell Only)");
        inv.setItem(0, createShopItem(Material.DIAMOND, 0, 500));
        inv.setItem(1, createShopItem(Material.GOLD_INGOT, 0, 200));
        inv.setItem(2, createShopItem(Material.IRON_INGOT, 0, 100));
        inv.setItem(3, createShopItem(Material.ANCIENT_DEBRIS, 0, 2000));
        player.openInventory(inv);
    }

    private void openFarmingMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Farming (Buy/Sell)");
        inv.setItem(0, createShopItem(Material.SUGAR_CANE, 15, 8));
        inv.setItem(1, createShopItem(Material.BAMBOO, 15, 8));
        inv.setItem(2, createShopItem(Material.WHEAT, 20, 10));
        inv.setItem(3, createShopItem(Material.CARROT, 20, 10));
        player.openInventory(inv);
    }

    private void openCombatMenu(Player player) {
        Inventory inv = Bukkit.createInventory(null, 9, ChatColor.GREEN + "Combat (Buy Only - $1M)");
        inv.setItem(0, createShopItem(Material.NETHERITE_SWORD, 1000000, 0));
        inv.setItem(1, createShopItem(Material.NETHERITE_CHESTPLATE, 1000000, 0));
        inv.setItem(2, createShopItem(Material.TOTEM_OF_UNDYING, 1000000, 0));
        inv.setItem(3, createShopItem(Material.BOW, 500000, 0));
        player.openInventory(inv);
    }

    private ItemStack createShopItem(Material mat, double buy, double sell) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            List<String> lore = new ArrayList<>();
            if (buy > 0) lore.add(ChatColor.YELLOW + "Buy: $" + String.format("%,.2f", buy) + " (Left Click)");
            if (sell > 0) lore.add(ChatColor.AQUA + "Sell: $" + String.format("%,.2f", sell) + " (Right Click)");
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private double getBuyPrice(Material mat) {
        if (mat == Material.NETHERITE_SWORD || mat == Material.NETHERITE_CHESTPLATE || mat == Material.TOTEM_OF_UNDYING) return 1000000.0;
        if (mat == Material.BOW) return 500000.0;
        if (mat == Material.STONE || mat == Material.OAK_LOG || mat == Material.DIRT || mat == Material.GLASS) return 20.0;
        if (mat == Material.SUGAR_CANE || mat == Material.BAMBOO || mat == Material.WHEAT || mat == Material.CARROT) return 15.0;
        return 0.0; // Ores cannot be bought
    }

    private double getSellPrice(Material mat) {
        if (mat == Material.NETHERITE_SWORD || mat == Material.NETHERITE_CHESTPLATE || mat == Material.TOTEM_OF_UNDYING || mat == Material.BOW) return 0.0; // Combat cannot be sold
        if (mat == Material.DIAMOND) return 500.0;
        if (mat == Material.GOLD_INGOT) return 200.0;
        if (mat == Material.IRON_INGOT) return 100.0;
        if (mat == Material.ANCIENT_DEBRIS) return 2000.0;
        if (mat == Material.STONE) return 10.0;
        if (mat == Material.OAK_LOG) return 12.0;
        if (mat == Material.DIRT) return 5.0;
        if (mat == Material.GLASS) return 15.0;
        if (mat == Material.SUGAR_Ceni || mat == Material.BAMBOO) return 8.0;
        if (mat == Material.WHEAT || mat == Material.CARROT) return 10.0;
        return 0.0;
    }
}
