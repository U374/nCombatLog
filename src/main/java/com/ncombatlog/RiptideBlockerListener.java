package com.ncombatlog;

import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/** Prevents Riptide trident activation while the player is combat-tagged. */
public final class RiptideBlockerListener implements Listener {

    private final NCombatLog plugin;

    public RiptideBlockerListener(NCombatLog plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRiptideAttempt(PlayerInteractEvent event) {
        if (!plugin.getConfig().getBoolean("riptide-blocker.enabled", true)) return;

        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!plugin.getCombatManager().isInCombat(player)) return;

        EquipmentSlot hand = event.getHand();
        if (hand == null) return;

        ItemStack item = hand == EquipmentSlot.HAND
                ? player.getInventory().getItemInMainHand()
                : player.getInventory().getItemInOffHand();

        if (item.getType() != Material.TRIDENT) return;
        if (item.getEnchantmentLevel(Enchantment.RIPTIDE) <= 0) return;

        event.setCancelled(true);
        player.sendMessage(plugin.getConfigManager().getMessage("cannot-use-riptide"));
    }
}
