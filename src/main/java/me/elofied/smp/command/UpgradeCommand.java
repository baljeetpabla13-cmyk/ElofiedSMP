package me.elofied.smp.command;

import me.elofied.smp.upgrade.UpgradeManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class UpgradeCommand implements CommandExecutor {
    private final UpgradeManager upgrades;
    private final boolean vault;

    public UpgradeCommand(UpgradeManager upgrades, boolean vault) {
        this.upgrades = upgrades;
        this.vault = vault;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "This command can only be used in-game.");
            return true;
        }
        if (vault) upgrades.openVault(player);
        else upgrades.openShop(player);
        return true;
    }
}