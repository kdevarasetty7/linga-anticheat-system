package io.github.linga.check;

import io.github.linga.Alerts;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;

public final class ExtraChecks implements Listener {
    private final Alerts alerts;
    private final Map<UUID, Long> pops = new HashMap<>(), loots = new HashMap<>();
    private final Map<UUID, Float> turns = new HashMap<>();

    public ExtraChecks(Alerts alerts) {
        this.alerts = alerts;
    }

    @EventHandler
    public void onLook(PlayerMoveEvent event) {
        float turn = Math.abs(event.getTo().getYaw() - event.getFrom().getYaw()) % 360;
        turns.put(event.getPlayer().getUniqueId(), Math.min(turn, 360 - turn));
    }

    @EventHandler
    public void onAim(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        var eye = player.getEyeLocation();
        var toTarget = event.getAttacked().getBoundingBox().getCenter().subtract(eye.toVector());
        if (turns.getOrDefault(player.getUniqueId(), 0f) > 40 && eye.getDirection().angle(toTarget) < 0.04) {
            alerts.repeated(player, "Aimbot A", "snapped onto target", 3);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCritical(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && event.isCritical() && player.getFallDistance() < 0.07) {
            alerts.repeated(player, "Criticals A", "critical without falling", 3);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTotemPop(EntityResurrectEvent event) {
        pops.put(event.getEntity().getUniqueId(), System.currentTimeMillis());
    }

    private void totem(Player player) {
        long since = System.currentTimeMillis() - pops.getOrDefault(player.getUniqueId(), 0L);
        if (since < 150) alerts.flag(player, "AutoTotem A", "new totem after " + since + " ms");
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (event.getOffHandItem().getType() == Material.TOTEM_OF_UNDYING) totem(event.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        var item = event.getCurrentItem();
        boolean isTotem = item != null && item.getType() == Material.TOTEM_OF_UNDYING;
        if (isTotem && (event.getClick() == ClickType.SWAP_OFFHAND || event.isShiftClick())) totem(player);

        if (event.isShiftClick() && event.getRawSlot() < event.getView().getTopInventory().getSize()
                && event.getView().getTopInventory().getType() == InventoryType.CHEST) {
            long now = System.currentTimeMillis();
            Long last = loots.put(player.getUniqueId(), now);
            if (last != null && now - last < 60) alerts.repeated(player, "ChestStealer A", "looting too fast", 10);
        }
    }
}
