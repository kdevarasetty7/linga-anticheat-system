package io.github.linga.check;

import io.github.linga.Alerts;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;

public final class MovementChecks implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, Long> exempt = new HashMap<>();
    private final Map<UUID, int[]> counts = new HashMap<>(); // {hovering, climbing, moves}
    private final Map<UUID, Long> windows = new HashMap<>();

    public MovementChecks(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    /** True if any non-passable block is within the box. */
    private static boolean touches(Player player, BoundingBox box) {
        for (int x = (int) Math.floor(box.getMinX()); x <= Math.floor(box.getMaxX()); x++)
            for (int y = (int) Math.floor(box.getMinY()); y <= Math.floor(box.getMaxY()); y++)
                for (int z = (int) Math.floor(box.getMinZ()); z <= Math.floor(box.getMaxZ()); z++) {
                    Block block = player.getWorld().getBlockAt(x, y, z);
                    if (!block.isPassable()) return true;
                }
        return false;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR
                || player.getAllowFlight() || player.isGliding() || player.isRiptiding()
                || player.isInsideVehicle() || player.isInWater() || player.isInLava()
                || player.isClimbing() || player.hasPotionEffect(PotionEffectType.LEVITATION)
                || player.hasPotionEffect(PotionEffectType.SLOW_FALLING)) {
            exempt.put(id, now + 2000);
        }
        if (now < exempt.getOrDefault(id, 0L)) {
            counts.remove(id);
            return;
        }
        int[] c = counts.computeIfAbsent(id, k -> new int[3]);

        if (event.hasChangedPosition()) {
            if (now - windows.getOrDefault(id, 0L) >= 1000) {
                if (c[2] > 26) alerts.repeated(player, "Timer A", c[2] + " moves in 1s", 3);
                windows.put(id, now);
                c[2] = 0;
            }
            c[2]++;
        }

        double dy = event.getTo().getY() - event.getFrom().getY();
        BoundingBox body = player.getBoundingBox();
        boolean ground = touches(player, body.clone().expand(0.1, 0.6, 0.1));
        c[0] = !ground && dy > -0.05 && event.hasChangedPosition() ? c[0] + 1 : 0;
        c[1] = !ground && dy > 0.1 && touches(player, body.clone().expand(0.1, 0, 0.1)) ? c[1] + 1 : 0;
        if (c[0] > 20) { alerts.flag(player, "Fly A", "hovering"); c[0] = 0; }
        if (c[1] > 8) { alerts.flag(player, "Spider A", "climbing a wall"); c[1] = 0; }
        if (!ground && dy < -0.5 && player.isOnGround()) {
            alerts.repeated(player, "NoFall A", "claimed ground while falling", 2);
        }
        if (event.getTo().clone().add(0, 1, 0).getBlock().getType().isOccluding()
                && !event.getFrom().clone().add(0, 1, 0).getBlock().getType().isOccluding()) {
            alerts.repeated(player, "Phase A", "moved into a solid block", 2);
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        exempt.put(event.getPlayer().getUniqueId(), System.currentTimeMillis() + 2000);
    }

    @EventHandler(ignoreCancelled = true)
    public void onVelocity(PlayerVelocityEvent event) {
        Player player = event.getPlayer();
        exempt.put(player.getUniqueId(), System.currentTimeMillis() + 2000);
        if (Math.hypot(event.getVelocity().getX(), event.getVelocity().getZ()) < 0.2) return;
        Location start = player.getLocation();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline() || player.isDead() || player.getWorld() != start.getWorld()) return;
            Location end = player.getLocation();
            if (Math.hypot(end.getX() - start.getX(), end.getZ() - start.getZ()) < 0.1
                    && !touches(player, player.getBoundingBox().expand(0.3, -0.1, 0.3))) {
                alerts.repeated(player, "AntiKB A", "ignored knockback", 2);
            }
        }, 10);
    }
}
