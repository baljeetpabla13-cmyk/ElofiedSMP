package me.elofied.smp.upgrade;

import me.elofied.smp.data.EloManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class UpgradeManager implements Listener {
    private static final int POTION_MAX_LEVEL = 5;
    private static final int STORAGE_MAX_LEVEL = 6;
    private static final int MAX_VAULT_SLOTS = 54;
    private static final int MAX_POTION_TICKS = 8 * 60 * 20;
    private static final Set<String> BENEFICIAL_EFFECTS = Set.of(
            "speed", "haste", "strength", "instant_health", "jump_boost",
            "regeneration", "resistance", "fire_resistance", "water_breathing",
            "invisibility", "night_vision", "health_boost", "absorption",
            "saturation", "luck", "dolphins_grace", "conduit_power", "slow_falling"
    );

    private final JavaPlugin plugin;
    private final EloManager elo;
    private final VaultManager vaults;
    private final Set<String> pendingPotionExtensions = new HashSet<>();
    private final Set<String> internalPotionExtensions = new HashSet<>();

    public UpgradeManager(JavaPlugin plugin, EloManager elo) {
        this.plugin = plugin;
        this.elo = elo;
        this.vaults = new VaultManager(plugin);
    }

    public void openShop(Player player) {
        ShopHolder holder = new ShopHolder(player.getUniqueId(), Menu.SHOP);
        Inventory inventory = Bukkit.createInventory(holder, 27, "§8ELO Upgrade Shop");
        holder.inventory = inventory;
        inventory.setItem(11, upgradeItem(Material.GOLDEN_APPLE, "§cExtra Hearts", "HEARTS", player,
                "§7Adds §c+2 max health §7(1 heart) per level.", "§7Unlimited upgrades; resets on death."));
        inventory.setItem(13, upgradeItem(Material.POTION, "§dPotion Duration", "POTIONS", player,
                "§7Makes positive potion effects last longer.", "§7+20% duration per level; 8-minute cap."));
        inventory.setItem(15, upgradeItem(Material.ENDER_CHEST, "§bExtra Storage", "STORAGE", player,
                "§7Unlocks a private ELO vault.", "§76 rows maximum (54 slots)."));
        inventory.setItem(22, namedItem(Material.BARRIER, "§cClose", List.of("§7Close this menu.")));
        player.openInventory(inventory);
    }

    public void openVault(Player player) {
        int level = Math.min(STORAGE_MAX_LEVEL, elo.getUpgradeLevel(player.getUniqueId(), "STORAGE"));
        int slots = Math.min(MAX_VAULT_SLOTS, level * 9);
        if (slots <= 0) {
            player.sendMessage(ChatColor.RED + "You need to buy an Extra Storage upgrade first. Use /eloshop.");
            return;
        }
        ShopHolder holder = new ShopHolder(player.getUniqueId(), Menu.VAULT);
        vaults.open(player, slots, holder);
    }

    public void applyHearts(Player player) {
        AttributeInstance maxHealth = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHealth == null) return;
        int level = elo.getUpgradeLevel(player.getUniqueId(), "HEARTS");
        double newMaximum = 20.0 + (level * 2.0);
        maxHealth.setBaseValue(newMaximum);
        if (player.getHealth() > newMaximum) player.setHealth(newMaximum);
    }

    private int maxLevel(String key) {
        return switch (key) {
            case "POTIONS" -> POTION_MAX_LEVEL;
            case "STORAGE" -> STORAGE_MAX_LEVEL;
            default -> Integer.MAX_VALUE;
        };
    }

    private ItemStack upgradeItem(Material material, String name, String key, Player player, String... description) {
        int level = elo.getUpgradeLevel(player.getUniqueId(), key);
        int maximum = maxLevel(key);
        int cost = getCost(key, level + 1);
        List<String> lore = new java.util.ArrayList<>(List.of(description));
        lore.add("");
        lore.add("§7Current level: §e" + level + (maximum == Integer.MAX_VALUE ? "" : "§7/§e" + maximum));
        if (level >= maximum) lore.add("§aMAX LEVEL");
        else {
            lore.add("§7Next level: §e" + (level + 1));
            lore.add("§7Cost: §6" + cost + " ELO");
            lore.add("§eClick to purchase");
        }
        return namedItem(material, name, lore);
    }

    private ItemStack namedItem(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private int getCost(String key, int nextLevel) {
        String path = "shop.prices." + key.toLowerCase() + ".base";
        int base = Math.max(1, plugin.getConfig().getInt(path, switch (key) {
            case "HEARTS" -> 250;
            case "POTIONS" -> 200;
            default -> 150;
        }));
        double multiplier = Math.max(1.0, plugin.getConfig().getDouble("shop.price-multiplier", 1.5));
        double calculated = Math.ceil(base * Math.pow(multiplier, Math.max(0, nextLevel - 1)));
        return calculated >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) calculated;
    }

    private void purchase(Player player, String key) {
        int level = elo.getUpgradeLevel(player.getUniqueId(), key);
        if (level >= maxLevel(key)) {
            player.sendMessage(ChatColor.YELLOW + "That upgrade is already max level.");
            return;
        }
        int cost = getCost(key, level + 1);
        int balance = elo.getElo(player.getUniqueId(), player.getName());
        if (balance < cost) {
            player.sendMessage(ChatColor.RED + "You need " + (cost - balance) + " more ELO for that upgrade.");
            return;
        }
        elo.addElo(player.getUniqueId(), player.getName(), -cost);
        elo.setUpgradeLevel(player.getUniqueId(), key, level + 1);
        if (key.equals("HEARTS")) applyHearts(player);
        player.sendMessage(ChatColor.GREEN + "Purchased " + key.toLowerCase() + " upgrade level "
                + (level + 1) + " for " + cost + " ELO!");
        openShop(player);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ShopHolder holder)) return;
        if (!holder.owner.equals(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        if (holder.menu == Menu.SHOP) {
            event.setCancelled(true);
            if (event.getClickedInventory() != event.getView().getTopInventory()) return;
            switch (event.getSlot()) {
                case 11 -> purchase(player, "HEARTS");
                case 13 -> purchase(player, "POTIONS");
                case 15 -> purchase(player, "STORAGE");
                case 22 -> player.closeInventory();
                default -> { }
            }
        } else {
            if (event.getClickedInventory() == event.getView().getTopInventory()) {
                int unlocked = Math.min(MAX_VAULT_SLOTS,
                        elo.getUpgradeLevel(player.getUniqueId(), "STORAGE") * 9);
                if (event.getSlot() >= unlocked) event.setCancelled(true);
            }
            Bukkit.getScheduler().runTask(plugin, () -> vaults.save(player.getUniqueId(),
                    event.getView().getTopInventory(), Math.min(MAX_VAULT_SLOTS,
                            elo.getUpgradeLevel(player.getUniqueId(), "STORAGE") * 9)));
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getView().getTopInventory().getHolder() instanceof ShopHolder holder)
                || holder.menu != Menu.VAULT) return;
        if (!holder.owner.equals(player.getUniqueId())) {
            event.setCancelled(true);
            return;
        }
        int unlocked = Math.min(MAX_VAULT_SLOTS, elo.getUpgradeLevel(player.getUniqueId(), "STORAGE") * 9);
        int topSize = event.getView().getTopInventory().getSize();
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < topSize && rawSlot >= unlocked) {
                event.setCancelled(true);
                return;
            }
        }
        Bukkit.getScheduler().runTask(plugin, () -> vaults.save(player.getUniqueId(),
                event.getView().getTopInventory(), unlocked));
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof ShopHolder holder)) return;
        if (holder.menu != Menu.VAULT) return;
        int slots = Math.min(MAX_VAULT_SLOTS, elo.getUpgradeLevel(player.getUniqueId(), "STORAGE") * 9);
        vaults.save(player.getUniqueId(), event.getInventory(), slots);
    }

    @EventHandler
    public void onPotionEffect(EntityPotionEffectEvent event) {
        if (event.isCancelled()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        PotionEffect incoming = event.getNewEffect();
        if (incoming == null || incoming.getDuration() < 1 || incoming.getDuration() == Integer.MAX_VALUE) return;
        String effectName = incoming.getType().getKey().getKey();
        if (!BENEFICIAL_EFFECTS.contains(effectName)) return;
        int level = elo.getUpgradeLevel(player.getUniqueId(), "POTIONS");
        if (level <= 0) return;

        String marker = player.getUniqueId() + ":" + effectName;
        if (internalPotionExtensions.contains(marker) || !pendingPotionExtensions.add(marker)) return;
        double multiplier = 1.0 + (level * plugin.getConfig().getDouble("shop.potion-duration-per-level", 0.20));

        Bukkit.getScheduler().runTask(plugin, () -> {
            pendingPotionExtensions.remove(marker);
            if (!player.isOnline()) return;
            PotionEffect active = player.getPotionEffect(incoming.getType());
            if (active == null || active.getDuration() == Integer.MAX_VALUE) return;
            int extendedDuration = (int) Math.min(MAX_POTION_TICKS,
                    Math.ceil(active.getDuration() * multiplier));
            if (extendedDuration <= active.getDuration()) return;

            internalPotionExtensions.add(marker);
            try {
                player.addPotionEffect(new PotionEffect(active.getType(), extendedDuration, active.getAmplifier(),
                        active.isAmbient(), active.hasParticles(), active.hasIcon()), true);
            } finally {
                internalPotionExtensions.remove(marker);
            }
        });
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> applyHearts(event.getPlayer()));
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Bukkit.getScheduler().runTask(plugin, () -> applyHearts(event.getPlayer()));
    }

    private enum Menu { SHOP, VAULT }

    public static final class ShopHolder implements InventoryHolder {
        private final UUID owner;
        private final Menu menu;
        Inventory inventory;

        private ShopHolder(UUID owner, Menu menu) {
            this.owner = owner;
            this.menu = menu;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }
}