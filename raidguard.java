package io.github.linga;

import io.papermc.paper.event.player.AsyncChatEvent;
import java.net.InetAddress;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;

public final class RaidGuard implements Listener {
    private final Plugin plugin;
    private final Set<UUID> known = ConcurrentHashMap.newKeySet();
    private final Map<UUID, InetAddress> online = new ConcurrentHashMap<>();
    private final Map<InetAddress, Deque<Long>> attempts = new HashMap<>();
    private final Deque<Long> newJoins = new ArrayDeque<>();
    private final Map<UUID, Deque<Long>> chat = new ConcurrentHashMap<>();
    private final Map<UUID, String> lastMessage = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> repeats = new ConcurrentHashMap<>();
    private volatile long lockdownUntil;

    public RaidGuard(Plugin plugin) {
        this.plugin = plugin;
        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) known.add(player.getUniqueId());
    }

    private int setting(String key) {
        return plugin.getConfig().getInt("raid." + key);
    }

    /** Records an event and returns how many happened inside the window. */
    private static int count(Deque<Long> times, long windowMs) {
        long now = System.currentTimeMillis();
        times.addLast(now);
        while (now - times.getFirst() > windowMs) times.removeFirst();
        return times.size();
    }

    public void setLockdown(boolean on) {
        lockdownUntil = on ? System.currentTimeMillis() + setting("lockdown-minutes") * 60_000L : 0;
        String message = "[Linga] Raid lockdown " + (on ? "ON: new players cannot join" : "OFF");
        // Join checks run off the main thread, so send the notice from the main thread.
        Bukkit.getScheduler().runTask(plugin, () -> {
            plugin.getLogger().warning(message);
            for (Player staff : Bukkit.getOnlinePlayers()) {
                if (staff.hasPermission("linga.alerts")) {
                    staff.sendMessage(Component.text(message, NamedTextColor.GOLD));
                }
            }
        });
    }

    private static void deny(AsyncPlayerPreLoginEvent event, String reason) {
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, Component.text(reason));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public synchronized void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        InetAddress address = event.getAddress();
        long now = System.currentTimeMillis();

        attempts.values().removeIf(times -> now - times.getLast() > 30_000);
        if (count(attempts.computeIfAbsent(address, a -> new ArrayDeque<>()), 30_000) > setting("max-attempts-per-ip")) {
            deny(event, "Too many connection attempts. Wait a moment.");
            return;
        }
        if (Collections.frequency(online.values(), address) >= setting("max-accounts-per-ip")) {
            deny(event, "Too many accounts from your network.");
            return;
        }
        if (known.contains(event.getUniqueId())) return;

        if (now >= lockdownUntil && count(newJoins, 10_000) > setting("max-new-players-per-10s")) {
            setLockdown(true);
        }
        if (now < lockdownUntil) deny(event, "The server is not taking new players right now.");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        known.add(player.getUniqueId());
        if (player.getAddress() != null) online.put(player.getUniqueId(), player.getAddress().getAddress());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        online.remove(id);
        chat.remove(id);
        lastMessage.remove(id);
        repeats.remove(id);
    }

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (player.hasPermission("linga.admin")) return;
        UUID id = player.getUniqueId();
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).toLowerCase(Locale.ROOT);
        int same = text.equals(lastMessage.put(id, text)) ? repeats.merge(id, 1, Integer::sum) : 1;
        if (same == 1) repeats.put(id, 1);
        int recent = count(chat.computeIfAbsent(id, k -> new ArrayDeque<>()), 5000);
        if (recent > setting("max-messages-per-5s") || same > setting("max-repeated-messages")) {
            event.setCancelled(true);
            player.sendMessage(Component.text("Slow down.", NamedTextColor.RED));
        }
    }
}
