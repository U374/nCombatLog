
package com.ncombatlog;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public final class RiptideBlockerListener implements Listener {

    private final NCombatLog plugin;

    public RiptideBlockerListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onRiptideAttempt(PlayerInteractEvent event) {

        if (!plugin.getConfig().getBoolean(
                "riptide-blocker.enabled", false)) {
            return;
        }

        Action action = event.getAction();

        // Handle both air and block right-clicks.
        if (action != Action.RIGHT_CLICK_AIR
                && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();

        if (!plugin.getCombatManager().isInCombat(player)) {
            return;
        }

        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.TRIDENT) {
            return;
        }

        if (item.getEnchantmentLevel(Enchantment.RIPTIDE) <= 0) {
            return;
        }

        // Cancel the complete interaction.
        event.setCancelled(true);
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);

        player.sendMessage(
                plugin.getConfigManager()
                        .getMessage("cannot-use-riptide")
        );
    }
}
