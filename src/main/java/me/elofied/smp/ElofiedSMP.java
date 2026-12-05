package me.elofied.smp;

import me.elofied.smp.command.EloAdminCommand;
import me.elofied.smp.command.EloCommand;
import me.elofied.smp.data.EloManager;
import me.elofied.smp.listener.EloDeathListener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class ElofiedSMP extends JavaPlugin {
    private EloManager eloManager;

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

        getServer().getPluginManager().registerEvents(new EloDeathListener(this, eloManager), this);
        Objects.requireNonNull(getCommand("elo")).setExecutor(new EloCommand(this, eloManager));
        Objects.requireNonNull(getCommand("eloadmin")).setExecutor(new EloAdminCommand(eloManager));
        getLogger().info("ElofiedSMP has been enabled.");
    }

    @Override
    public void onDisable() {
        if (eloManager != null) eloManager.close();
    }
}
