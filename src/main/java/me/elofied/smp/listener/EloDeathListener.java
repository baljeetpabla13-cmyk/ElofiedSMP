package me.elofied.smp.listener;

import me.elofied.smp.data.EloManager;
import org.bukkit.ChatColor;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;

public final class EloDeathListener implements Listener {
    private final JavaPlugin plugin;
    private final EloManager eloManager;

    public EloDeathListener(JavaPlugin plugin, EloManager eloManager) {
        this.plugin = plugin;
        this.eloManager = eloManager;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            int reward = Math.max(0, plugin.getConfig().getInt("kill-reward", 15));
            int penalty = Math.max(0, plugin.getConfig().getInt("pvp-death-penalty", 10));
            int killerBalance = eloManager.addElo(killer.getUniqueId(), killer.getName(), reward);
            int victimBalance = eloManager.addElo(victim.getUniqueId(), victim.getName(), -penalty);
            if (reward > 0) killer.sendMessage(ChatColor.GREEN + "+" + reward + " ELO for killing " + victim.getName() + "! " + ChatColor.GRAY + "Balance: " + killerBalance);
            victim.sendMessage(ChatColor.RED + "-" + penalty + " ELO for being killed by " + killer.getName() + ". " + ChatColor.GRAY + "Balance: " + victimBalance);
            return;
        }

        String damageCause = victim.getLastDamageCause() == null ? "CUSTOM" : victim.getLastDamageCause().getCause().name();
        String penaltyKey = damageCause;
        if (victim.getLastDamageCause() instanceof EntityDamageByEntityEvent damageEvent
                && damageEvent.getDamager() instanceof Creeper) {
            penaltyKey = "CREEPER";
        }

        int penalty = Math.max(0, plugin.getConfig().getInt(
                "death-penalties." + penaltyKey,
                plugin.getConfig().getInt("default-death-penalty", 15)));
        int newBalance = eloManager.addElo(victim.getUniqueId(), victim.getName(), -penalty);
        victim.sendMessage(ChatColor.RED + "-" + penalty + " ELO for dying (" + penaltyKey + "). "
                + ChatColor.GRAY + "Balance: " + newBalance);
    }
}
