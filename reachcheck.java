package io.github.linga.check;

import io.github.linga.Alerts;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

public final class ReachCheck implements Listener {
    private static final int HISTORY = 20; // ticks, about one second

    private final Plugin plugin;
    private final Alerts alerts;
    // Recent hitboxes of each player, newest first.
    private final Map<UUID, ArrayDeque<BoundingBox>> history = new HashMap<>();

    public ReachCheck(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
        Bukkit.getScheduler().runTaskTimer(plugin, this::record, 1, 1);
    }

    private void record() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            var boxes = history.computeIfAbsent(player.getUniqueId(), id -> new ArrayDeque<>());
            boxes.addFirst(player.getBoundingBox());
            if (boxes.size() > HISTORY) boxes.removeLast();
        }
    }

    private static double distance(Vector eye, BoundingBox box) {
        return eye.distance(new Vector(
                Math.clamp(eye.getX(), box.getMinX(), box.getMaxX()),
                Math.clamp(eye.getY(), box.getMinY(), box.getMaxY()),
                Math.clamp(eye.getZ(), box.getMinZ(), box.getMaxZ())));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)
                || event.getCause() != DamageCause.ENTITY_ATTACK
                || player.getGameMode() == GameMode.CREATIVE) return;

        Vector eye = player.getEyeLocation().toVector();
        double distance = distance(eye, event.getEntity().getBoundingBox());

        if (event.getEntity() instanceof Player target) {
            // The attacker sees the target late, so use the closest recent position.
            int ticks = Math.min(HISTORY, player.getPing() / 50 + 4);
            for (BoundingBox box : history.getOrDefault(target.getUniqueId(), new ArrayDeque<>())) {
                if (ticks-- <= 0) break;
                distance = Math.min(distance, distance(eye, box));
            }
            if (distance > plugin.getConfig().getDouble("checks.reach.player-max-distance")) {
                alerts.repeated(player, "Reach A", String.format("%.2f blocks", distance), 3);
            }
        } else if (distance > plugin.getConfig().getDouble("checks.reach.max-distance")) {
            alerts.flag(player, "Reach A", String.format("%.2f blocks", distance));
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        history.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        history.remove(event.getPlayer().getUniqueId());
    }
}
