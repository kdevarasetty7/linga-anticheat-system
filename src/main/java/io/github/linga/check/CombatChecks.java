package io.github.linga.check;

import io.github.linga.Alerts;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.plugin.Plugin;

public final class CombatChecks implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, Long> swings = new HashMap<>();
    private final Map<UUID, Map.Entry<Integer, UUID>> targets = new HashMap<>();

    public CombatChecks(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent event) {
        swings.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onAttack(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        var type = player.getOpenInventory().getType();
        if (player.isHandRaised() || (type != InventoryType.CRAFTING && type != InventoryType.CREATIVE)) {
            alerts.repeated(player, "Killaura A", "attacked while busy", 3);
        }
        var target = Map.entry(Bukkit.getCurrentTick(), event.getAttacked().getUniqueId());
        var last = targets.put(id, target);
        if (last != null && last.getKey().equals(target.getKey()) && !last.getValue().equals(target.getValue())) {
            alerts.flag(player, "Killaura C", "two targets in one tick");
        }
        // The swing arrives just after the attack, so look a few ticks later.
        long time = System.currentTimeMillis();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && swings.getOrDefault(id, 0L) < time - 150) {
                alerts.repeated(player, "Killaura B", "no arm swing", 3);
            }
        }, 4);
    }

    @EventHandler(ignoreCancelled = true)
    public void onOffhand(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && player.isSprinting()
                && (event.getClick() == ClickType.SWAP_OFFHAND || event.getRawSlot() == 45)) {
            alerts.repeated(player, "AutoOffhand A", "moved offhand item while sprinting", 2);
        }
    }
}
