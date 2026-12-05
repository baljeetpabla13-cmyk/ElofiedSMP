package me.elofied.smp.upgrade;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class VaultManager {
    private final JavaPlugin plugin;

    public VaultManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public Inventory open(Player player, int slots, InventoryHolder holder) {
        int size = Math.max(9, Math.min(45, ((slots + 8) / 9) * 9));
        Inventory inventory = Bukkit.createInventory(holder, size, "§8ELO Vault");
        if (holder instanceof UpgradeManager.ShopHolder shopHolder) shopHolder.inventory = inventory;
        File file = getFile(player.getUniqueId());
        if (file.exists()) {
            YamlConfiguration data = YamlConfiguration.loadConfiguration(file);
            for (int slot = 0; slot < Math.min(slots, size); slot++) {
                ItemStack item = data.getItemStack("items." + slot);
                if (item != null) inventory.setItem(slot, item);
            }
        }
        player.openInventory(inventory);
        return inventory;
    }

    public void save(UUID uuid, Inventory inventory, int slots) {
        YamlConfiguration data = new YamlConfiguration();
        for (int slot = 0; slot < Math.min(slots, inventory.getSize()); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null) data.set("items." + slot, item);
        }
        File file = getFile(uuid);
        try {
            data.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save vault for " + uuid + ": " + exception.getMessage());
        }
    }

    private File getFile(UUID uuid) {
        File directory = new File(plugin.getDataFolder(), "vaults");
        if (!directory.exists() && !directory.mkdirs()) {
            plugin.getLogger().warning("Could not create vault storage directory.");
        }
        return new File(directory, uuid + ".yml");
    }
}