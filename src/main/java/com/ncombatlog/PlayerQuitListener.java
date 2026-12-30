package com.ncombatlog;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public class PlayerQuitListener implements Listener {

    private final NCombatLog plugin;

    public PlayerQuitListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    private void spawnSafeLightning(Location location) {
        if (location == null || location.getWorld() == null) return;
        location.getWorld().strikeLightningEffect(location.clone().add(0, 2, 0));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        final Player logger = event.getPlayer();
        final UUID loggerId = logger.getUniqueId();
        final CombatManager manager = plugin.getCombatManager();

        // Never punish players who leave because the server is stopping/restarting.
        if (plugin.isServerStopping() || KickListener.consumeShutdownKick(loggerId)) {
            manager.remove(logger);
            return;
        }

        if (!manager.isInCombat(logger)) return;

        final UUID opponentId = manager.getLastOpponent(logger);
        final Player opponent = opponentId == null ? null : Bukkit.getPlayer(opponentId);
        final int mode = plugin.getConfig().getInt("action-mode", 2);

        // Capture Bukkit data while still on the server thread. Do not access Player
        // objects from the asynchronous webhook task after the disconnect.
        if (mode == 1 || mode == 2) {
            final String loggerName = logger.getName();
            final String opponentName = opponent == null ? "Unknown" : opponent.getName();
            final int loggerPing = safePing(logger);
            final int opponentPing = opponent == null ? -1 : safePing(opponent);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () ->
                    plugin.getDiscord().logCombatSnapshot(
                            loggerName, opponentName, loggerPing, opponentPing));
        }

        if (mode == 2 || mode == 3) {
            // PlayerQuitEvent runs on the main thread while the quitting Player
            // entity is still available. Setting health to zero invokes Bukkit's
            // normal death pipeline (PlayerDeathEvent, drops, other plugins).
            if (plugin.getConfig().getBoolean("summon-lightning-on-combat-log-death")) {
                spawnSafeLightning(logger.getLocation());
            }

            try {
                if (logger.isDead()) {
                    // Already dead; nothing else to do.
                } else {
                    logger.setHealth(0.0);
                }
            } catch (IllegalArgumentException | IllegalStateException ex) {
                plugin.getLogger().warning("Could not kill combat logger " + loggerNameSafe(logger)
                        + " during quit: " + ex.getMessage());
            }
        }

        manager.remove(logger);
        if (opponent != null) {
            manager.remove(opponent);
        }
    }

    private int safePing(Player player) {
        try {
            return player.getPing();
        } catch (Exception ignored) {
            return -1;
        }
    }

    private String loggerNameSafe(Player player) {
        try {
            return player.getName();
        } catch (Exception ignored) {
            return player.getUniqueId().toString();
        }
    }
}
