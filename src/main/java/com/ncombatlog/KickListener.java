package com.ncombatlog;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class KickListener implements Listener {

    private static final Set<UUID> SHUTDOWN_KICKS = ConcurrentHashMap.newKeySet();

    private final NCombatLog plugin;

    public KickListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        // A graceful stop/restart is detected independently by ShutdownListener.
        // This reason check is a fallback for server implementations that
        // explicitly kick players with a shutdown-related message.
        if (plugin.isServerStopping() || isShutdownReason(event.getReason())) {
            SHUTDOWN_KICKS.add(event.getPlayer().getUniqueId());
        }
    }

    public static boolean consumeShutdownKick(UUID playerId) {
        return SHUTDOWN_KICKS.remove(playerId);
    }

    private boolean isShutdownReason(String reason) {
        if (reason == null) return false;

        String normalized = reason.toLowerCase(Locale.ROOT);
        return normalized.contains("server closed")
                || normalized.contains("server is shutting down")
                || normalized.contains("server shutting down")
                || normalized.contains("server is restarting")
                || normalized.contains("server restarting");
    }
}
