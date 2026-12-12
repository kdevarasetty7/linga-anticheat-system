package io.github.linga.check;

import io.github.linga.Alerts;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class NukerCheck implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    // Per player: {server tick, blocks broken in that tick}
    private final Map<UUID, int[]> breaks = new HashMap<>();

    public NukerCheck(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        var player = event.getPlayer();
        // Skip creative and blocks that break instantly, such as tall grass.
        if (player.getGameMode() == GameMode.CREATIVE
                || event.getBlock().getType().getHardness() == 0) return;

        int tick = Bukkit.getCurrentTick();
        int[] state = breaks.computeIfAbsent(player.getUniqueId(), id -> new int[2]);
        if (state[0] != tick) {
            state[0] = tick;
            state[1] = 0;
        }
        int max = plugin.getConfig().getInt("checks.nuker.max-blocks-per-tick");
        if (++state[1] == max + 1) {
            alerts.flag(player, "Nuker A", "more than " + max + " blocks in one tick");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        breaks.remove(event.getPlayer().getUniqueId());
    }
}
