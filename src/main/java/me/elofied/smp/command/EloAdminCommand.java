package me.elofied.smp.command;

import me.elofied.smp.data.EloManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public final class EloAdminCommand implements CommandExecutor {
    private final EloManager eloManager;

    public EloAdminCommand(EloManager eloManager) {
        this.eloManager = eloManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("elofied.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }
        if (args.length != 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /eloadmin <give|take|set> <player> <amount>");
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
