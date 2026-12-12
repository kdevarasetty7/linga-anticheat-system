package io.github.linga.check;

import io.github.linga.Alerts;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

public final class AutoClickerCheck implements Listener {
    private final Plugin plugin;
    private final Alerts alerts;
    private final Map<UUID, ArrayDeque<Long>> attacks = new HashMap<>();

    public AutoClickerCheck(Plugin plugin, Alerts alerts) {
        this.plugin = plugin;
        this.alerts = alerts;
    }

    @EventHandler
    public void onAttack(PrePlayerAttackEntityEvent event) {
        long now = System.currentTimeMillis();
        var times = attacks.computeIfAbsent(event.getPlayer().getUniqueId(), id -> new ArrayDeque<>());
        times.add(now);
        while (now - times.getFirst() > 1000) times.removeFirst();
        if (times.size() > plugin.getConfig().getInt("checks.autoclicker.max-cps")) {
            alerts.flag(event.getPlayer(), "AutoClicker A", times.size() + " attacks in 1s");
            times.clear();
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        attacks.remove(event.getPlayer().getUniqueId());
    }
}
