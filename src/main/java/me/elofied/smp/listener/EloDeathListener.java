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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class EloDeathListener implements Listener {
    private final JavaPlugin plugin;
    private final EloManager eloManager;
    private final Map<UUID, KillStreak> killStreaks = new HashMap<>();

    public EloDeathListener(JavaPlugin plugin, EloManager eloManager) {
        this.plugin = plugin;
        this.eloManager = eloManager;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        // Bonus hearts are temporary progression: any death resets the upgrade.
        eloManager.setUpgradeLevel(victim.getUniqueId(), "HEARTS", 0);

        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            UUID killerId = killer.getUniqueId();
            UUID victimId = victim.getUniqueId();
            KillStreak previous = killStreaks.get(killerId);
            int streak = previous != null && previous.victimId().equals(victimId)
                    ? previous.count() + 1 : 1;
            killStreaks.put(killerId, new KillStreak(victimId, streak));

            int reward = Math.max(0, plugin.getConfig().getInt("kill-reward", 15));
            int penalty = Math.max(0, plugin.getConfig().getInt("pvp-death-penalty", 10));
            boolean farmBlocked = streak > 3;
            int killerBalance = farmBlocked
                    ? eloManager.getElo(killerId, killer.getName())
                    : eloManager.addElo(killerId, killer.getName(), reward);
            int victimBalance = eloManager.addElo(victimId, victim.getName(), -penalty);

            if (farmBlocked) {
                killer.sendMessage(ChatColor.RED + "No ELO: you have reached the 3-kill limit on "
                        + victim.getName() + ". Kill a different player to reset your streak. "
                        + ChatColor.GRAY + "Balance: " + killerBalance);
            } else if (reward > 0) {
                killer.sendMessage(ChatColor.GREEN + "+" + reward + " ELO for killing " + victim.getName()
                        + "! " + ChatColor.GRAY + "Balance: " + killerBalance);
            }
            victim.sendMessage(ChatColor.RED + "-" + penalty + " ELO for being killed by "
                    + killer.getName() + ". " + ChatColor.GRAY + "Balance: " + victimBalance);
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

    private record KillStreak(UUID victimId, int count) { }
}