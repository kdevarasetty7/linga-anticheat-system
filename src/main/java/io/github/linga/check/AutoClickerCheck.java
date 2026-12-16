package io.github.linga.check;

import io.github.linga.Alerts;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class AutoClickerCheck implements Listener {
    private static final int SAMPLE = 40; // clicks compared by the consistency check

    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, ArrayDeque<Long>> attacks = new HashMap<>();
    private final Map<UUID, Integer> lastTick = new HashMap<>();
    private final Map<UUID, ArrayDeque<Integer>> gaps = new HashMap<>();

    public AutoClickerCheck(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    @EventHandler
    public void onAttack(PrePlayerAttackEntityEvent event) {
        var player = event.getPlayer();
        UUID id = player.getUniqueId();

        // A: too many attacks in one second.
        long now = System.currentTimeMillis();
        var times = attacks.computeIfAbsent(id, k -> new ArrayDeque<>());
        times.add(now);
        while (now - times.getFirst() > 1000) times.removeFirst();
        if (times.size() > plugin.getConfig().getInt("checks.autoclicker.max-cps")) {
            alerts.flag(player, "AutoClicker A", times.size() + " attacks in 1s");
            times.clear();
        }

        // B: attacks spaced too evenly. Packets are handled once per tick, so measure in ticks.
        int tick = Bukkit.getCurrentTick();
        Integer previous = lastTick.put(id, tick);
        var recent = gaps.computeIfAbsent(id, k -> new ArrayDeque<>());
        if (previous == null || tick - previous > 10) {
            recent.clear(); // a pause, so start a new streak
            return;
        }
        if (tick == previous) return; // two attacks in the same tick
        recent.add(tick - previous);
        if (recent.size() < SAMPLE) return;

        double mean = recent.stream().mapToInt(Integer::intValue).average().orElse(0);
        double variance = recent.stream().mapToDouble(g -> (g - mean) * (g - mean)).average().orElse(0);
        recent.clear();
        if (mean <= 4 && Math.sqrt(variance) < plugin.getConfig().getDouble("checks.autoclicker.min-spread")) {
            alerts.flag(player, "AutoClicker B", String.format("spread %.2f ticks, %.1f cps", Math.sqrt(variance), 20 / mean));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        attacks.remove(id);
        lastTick.remove(id);
        gaps.remove(id);
    }
}
