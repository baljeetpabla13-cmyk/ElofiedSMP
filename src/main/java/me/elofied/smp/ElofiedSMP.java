package me.elofied.smp;

import me.elofied.smp.command.EloAdminCommand;
import me.elofied.smp.command.EloCommand;
import me.elofied.smp.data.EloManager;
import me.elofied.smp.listener.EloDeathListener;
import me.elofied.smp.upgrade.UpgradeManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class ElofiedSMP extends JavaPlugin {
    private EloManager eloManager;
    private UpgradeManager upgradeManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        try {
            eloManager = new EloManager(this);
        } catch (Exception exception) {
            getLogger().severe("Could not initialise the ELO database: " + exception.getMessage());
            exception.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        upgradeManager = new UpgradeManager(this, eloManager);
        getServer().getPluginManager().registerEvents(new EloDeathListener(this, eloManager), this);
        getServer().getPluginManager().registerEvents(upgradeManager, this);
        Objects.requireNonNull(getCommand("elo")).setExecutor(new EloCommand(this, eloManager));
        Objects.requireNonNull(getCommand("eloadmin")).setExecutor(new EloAdminCommand(this, eloManager));
        Objects.requireNonNull(getCommand("eloshop")).setExecutor(new me.elofied.smp.command.UpgradeCommand(upgradeManager, false));
        Objects.requireNonNull(getCommand("elovault")).setExecutor(new me.elofied.smp.command.UpgradeCommand(upgradeManager, true));
        getLogger().info("ElofiedSMP has been enabled.");
    }

    @Override
    public void onDisable() {
        if (eloManager != null) eloManager.close();
    }
}
