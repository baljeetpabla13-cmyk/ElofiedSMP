package me.elofied.smp.command;

import me.elofied.smp.data.EloManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class EloAdminCommand implements CommandExecutor {
    private final JavaPlugin plugin;
    private final EloManager eloManager;

    public EloAdminCommand(JavaPlugin plugin, EloManager eloManager) {
        this.plugin = plugin;
        this.eloManager = eloManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("elofied.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "ElofiedSMP config reloaded.");
            return true;
        }

        if (args.length == 4 && args[0].equalsIgnoreCase("upgrade")) {
            OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
            if (target.getName() == null) {
                sender.sendMessage(ChatColor.RED + "That player has never joined this server.");
                return true;
            }
            String key = switch (args[2].toLowerCase()) {
                case "hearts" -> "HEARTS";
                case "potions", "potion" -> "POTIONS";
                case "storage", "vault" -> "STORAGE";
                default -> null;
            };
            if (key == null) {
                sender.sendMessage(ChatColor.RED + "Upgrade must be hearts, potions, or storage.");
                return true;
            }
            int level;
            try {
                level = Integer.parseInt(args[3]);
                int max = switch (key) {
                    case "POTIONS" -> 5;
                    case "STORAGE" -> 6;
                    default -> Integer.MAX_VALUE;
                };
                if (level < 0 || level > max) throw new NumberFormatException();
            } catch (NumberFormatException exception) {
                sender.sendMessage(ChatColor.RED + "Invalid level. Hearts are unlimited, potions max at 5, storage maxes at 6.");
                return true;
            }
            eloManager.setUpgradeLevel(target.getUniqueId(), key, level);
            Player online = target.getPlayer();
            if (online != null && key.equals("HEARTS")) {
                double maximum = 20.0 + (level * 2.0);
                var attribute = online.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH);
                if (attribute != null) {
                    attribute.setBaseValue(maximum);
                    if (online.getHealth() > maximum) online.setHealth(maximum);
                }
            }
            sender.sendMessage(ChatColor.GREEN + "Set " + target.getName() + "'s " + key.toLowerCase()
                    + " upgrade to level " + level + ".");
            return true;
        }

        if (args.length != 3) {
            sender.sendMessage(ChatColor.YELLOW + "ELO admin commands:");
            sender.sendMessage(ChatColor.GRAY + "/eloadmin <give|take|set> <player> <amount>");
            sender.sendMessage(ChatColor.GRAY + "/eloadmin upgrade <player> <hearts|potions|storage> <level>");
            sender.sendMessage(ChatColor.GRAY + "/eloadmin reload");
            return true;
        }

        String action = args[0].toLowerCase();
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
        if (target.getName() == null) {
            sender.sendMessage(ChatColor.RED + "That player has never joined this server.");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[2]);
            if (amount < 0) throw new NumberFormatException();
        } catch (NumberFormatException exception) {
            sender.sendMessage(ChatColor.RED + "Amount must be a non-negative whole number.");
            return true;
        }

        switch (action) {
            case "give" -> eloManager.addElo(target.getUniqueId(), target.getName(), amount);
            case "take" -> eloManager.addElo(target.getUniqueId(), target.getName(), -amount);
            case "set" -> eloManager.setElo(target.getUniqueId(), target.getName(), amount);
            default -> {
                sender.sendMessage(ChatColor.RED + "Action must be give, take, or set.");
                return true;
            }
        }

        int balance = eloManager.getElo(target.getUniqueId(), target.getName());
        sender.sendMessage(ChatColor.GREEN + "Updated " + target.getName() + "'s ELO to " + balance + ".");
        return true;
    }
}