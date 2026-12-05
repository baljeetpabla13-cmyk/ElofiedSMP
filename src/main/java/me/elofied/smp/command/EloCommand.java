package me.elofied.smp.command;

import me.elofied.smp.data.EloManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class EloCommand implements CommandExecutor {
    private final JavaPlugin plugin;
    private final EloManager eloManager;

    public EloCommand(JavaPlugin plugin, EloManager eloManager) {
        this.plugin = plugin;
        this.eloManager = eloManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("top")) {
            int limit = Math.max(1, plugin.getConfig().getInt("leaderboard-size", 10));
            List<EloManager.LeaderboardEntry> entries = eloManager.getTopPlayers(limit);
            sender.sendMessage(ChatColor.GOLD + "===== ELO LEADERBOARD =====");
            if (entries.isEmpty()) {
                sender.sendMessage(ChatColor.GRAY + "No players have earned ELO yet.");
                return true;
            }
            for (int i = 0; i < entries.size(); i++) {
                EloManager.LeaderboardEntry entry = entries.get(i);
                sender.sendMessage(ChatColor.YELLOW + "#" + (i + 1) + " " + ChatColor.WHITE + entry.name()
                        + ChatColor.GRAY + " - " + ChatColor.AQUA + entry.elo() + " ELO");
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Console usage: /elo top");
            return true;
        }
        int balance = eloManager.getElo(player.getUniqueId(), player.getName());
        player.sendMessage(ChatColor.GOLD + "Your ELO: " + ChatColor.AQUA + balance);
        return true;
    }
}
