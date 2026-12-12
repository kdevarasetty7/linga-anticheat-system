package io.github.linga.check;

import io.github.linga.Alerts;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;

public final class PlayerChecks implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, Long> moved = new HashMap<>(), swung = new HashMap<>();

    public PlayerChecks(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Bedrock players joining through Geyser may have other name formats.
        if (player.getName().length() > 16) alerts.flag(player, "Namespoof A", "name too long");
        if (!player.getName().matches("[A-Za-z0-9_]+")) alerts.flag(player, "Namespoof B", "invalid characters");
        player.getScheduler().runDelayed(plugin, task -> {
            int view = player.getClientViewDistance();
            if (view < 2 || view > 32) alerts.flag(player, "BadPackets 5", "view distance " + view);
        }, null, 100);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (Math.abs(event.getTo().getPitch()) > 90) {
            alerts.flag(player, "BadPackets 1", "impossible head angle");
        }
        if (event.getFrom().distanceSquared(event.getTo()) > 0.01) {
            moved.put(player.getUniqueId(), System.currentTimeMillis());
        }
        if (!player.isSprinting()) return;
        if (player.hasPotionEffect(PotionEffectType.BLINDNESS)) alerts.repeated(player, "InvalidSprint A", "blind", 40);
        if (player.isSneaking()) alerts.repeated(player, "InvalidSprint C", "sneaking", 10);
        if (player.isInsideVehicle()) alerts.repeated(player, "InvalidSprint E", "riding", 10);
        if (player.getFoodLevel() <= 6 && !player.getAllowFlight()) {
            alerts.repeated(player, "InvalidSprint F", "too hungry", 10);
        }
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent event) {
        swung.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        long now = System.currentTimeMillis();
        // Chat runs off the main thread, so move back before reading the player.
        player.getScheduler().run(plugin, task -> {
            UUID id = player.getUniqueId();
            var open = player.getOpenInventory().getType();
            if (now - moved.getOrDefault(id, 0L) < 100) alerts.repeated(player, "Spammer A", "chat while moving", 3);
            if (now - swung.getOrDefault(id, 0L) < 100) alerts.repeated(player, "Spammer B", "chat while swinging", 2);
            if (player.isHandRaised()) alerts.repeated(player, "Spammer C", "chat while using an item", 2);
            if (open != InventoryType.CRAFTING && open != InventoryType.CREATIVE) {
                alerts.flag(player, "Spammer D", "chat with a container open");
            }
        }, null);
    }
}
