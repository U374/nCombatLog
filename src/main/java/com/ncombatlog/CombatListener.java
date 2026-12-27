package com.ncombatlog;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.projectiles.ProjectileSource;

public class CombatListener implements Listener {

    private final NCombatLog plugin;

    public CombatListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {

        // ing dmg type
        if (event.isCancelled()) return;

        // dmg val check
        if (event.getFinalDamage() <= 0) return;

        if (!(event.getEntity() instanceof Player)) return;
        Player victim = (Player) event.getEntity();

        Player attacker = null;

        if (event.getDamager() instanceof Player) {
            attacker = (Player) event.getDamager();
        }
        // Projectile-based damage
        else if (event.getDamager() instanceof Projectile) {
            Projectile projectile = (Projectile) event.getDamager();
            ProjectileSource source = projectile.getShooter();
            if (source instanceof Player) {
                attacker = (Player) source;
            }
        }

        // valid attacker
        if (attacker == null) return;

        // self dmg case
        if (victim.getUniqueId().equals(attacker.getUniqueId())) return;

        // GM check
        if (victim.isInvulnerable() || victim.getGameMode() == GameMode.CREATIVE || victim.getGameMode() == GameMode.SPECTATOR) return;
        if (attacker.isInvulnerable() || attacker.getGameMode() == GameMode.CREATIVE || attacker.getGameMode() == GameMode.SPECTATOR) return;

        // ing damage sources 
        if (plugin.getConfigManager().isIgnored(event.getCause().name())) return;

        // add to the combat
        plugin.getCombatManager().tag(victim, attacker);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player dead = event.getEntity();

        // Capture combat state before removing it. Combat-log deaths use
        // Bukkit's normal death pipeline, allowing Minecraft and other plugins
        // to apply their usual item-drop rules and protections.
        boolean combatLogDeath = plugin.getCombatManager().isInCombat(dead);

        if (combatLogDeath && !plugin.getConfig().getBoolean("drop-item")) {
            // Keep the existing config behavior: no drops and inventory lost,
            // even if the server's keepInventory gamerule is enabled.
            event.setKeepInventory(false);
            event.getDrops().clear();
        }

        UUID opponentUUID = plugin.getCombatManager().getLastOpponent(dead);
        plugin.getCombatManager().remove(dead);

        if (opponentUUID != null) {
            Player opponent = Bukkit.getPlayer(opponentUUID);
            if (opponent != null && opponent.isOnline()) {
                plugin.getCombatManager().remove(opponent);
                opponent.sendMessage(plugin.getConfigManager().getMessage("combat-end"));
            }
        }
    }
}
