package com.ncombatlog;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.Locale;

/**
 * Detects orderly server stop/restart commands before Bukkit starts disconnecting
 * players. This closes the timing gap where PlayerQuitEvent can run before
 * this plugin's onDisable() callback.
 */
public class ShutdownListener implements Listener {

    private final NCombatLog plugin;

    public ShutdownListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onServerCommand(ServerCommandEvent event) {
        String command = event.getCommand();
        if (command == null) return;

        String normalized = command.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }

        if (normalized.isEmpty()) return;

        String rootCommand = normalized.split("\\s+", 2)[0];
        int namespaceSeparator = rootCommand.indexOf(':');
        if (namespaceSeparator >= 0) {
            rootCommand = rootCommand.substring(namespaceSeparator + 1);
        }

        if (rootCommand.equals("stop") || rootCommand.equals("restart")) {
            plugin.markServerStopping();
            plugin.getLogger().info("Server stop/restart detected; combat logout punishments are disabled for shutdown.");
        }
    }
}
