package io.github.linga.check;

import io.github.linga.Alerts;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.plugin.Plugin;

public final class SpeedCheck implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, Double> buffers = new HashMap<>();
    private final Map<UUID, Long> exemptUntil = new HashMap<>();

    public SpeedCheck(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    private void exempt(Player player, long millis) {
        exemptUntil.merge(player.getUniqueId(), System.currentTimeMillis() + millis, Math::max);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR
                || player.getAllowFlight() || player.isGliding() || player.isRiptiding()
                || player.isInsideVehicle()
                || event.getFrom().clone().subtract(0, 1, 0).getBlock().getType().name().contains("ICE")) {
            exempt(player, 2000);
            return;
        }
        UUID id = player.getUniqueId();
        if (System.currentTimeMillis() < exemptUntil.getOrDefault(id, 0L)) return;

        Location from = event.getFrom();
        Location to = event.getTo();
        double distance = Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ());

        // Scale the limit for speed effects and attributes; 0.13 is the sprinting value.
        var attribute = player.getAttribute(Attribute.MOVEMENT_SPEED);
        double scale = attribute == null ? 1 : Math.max(1, attribute.getValue() / 0.13);
        double limit = plugin.getConfig().getDouble("checks.speed.max-blocks-per-move") * scale;

        double buffer = buffers.getOrDefault(id, 0.0);
        buffer = distance > limit ? buffer + 1 : Math.max(0, buffer - 0.25);
        if (buffer > plugin.getConfig().getDouble("checks.speed.buffer")) {
            alerts.flag(player, "Speed A", String.format("%.2f blocks", distance));
            buffer = 0;
        }
        buffers.put(id, buffer);
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        exempt(event.getPlayer(), 1000);
    }

    @EventHandler
    public void onVelocity(PlayerVelocityEvent event) {
        exempt(event.getPlayer(), 2000);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        buffers.remove(id);
        exemptUntil.remove(id);
    }
}
