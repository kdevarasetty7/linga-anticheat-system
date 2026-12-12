package io.github.linga;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class Alerts {
    private final Map<UUID, Map<String, Integer>> history = new HashMap<>();
    private final Map<String, long[]> streaks = new HashMap<>();
    private final Set<UUID> muted = new HashSet<>();

    public void flag(Player player, String check, String detail) {
        var config = JavaPlugin.getPlugin(LingaPlugin.class).getConfig();
        String group = check.split(" ")[0].toLowerCase(Locale.ROOT);
        if (!config.getBoolean("checks." + group + ".enabled", true)
                || config.getStringList("disabled-checks").contains(check)) return;
        int count = history.computeIfAbsent(player.getUniqueId(), id -> new TreeMap<>())
                .merge(check, 1, Integer::sum);
        String message = "[Linga] " + player.getName() + " failed " + check + " (" + detail + ") x" + count;
        Bukkit.getLogger().info(message);
        for (Player staff : Bukkit.getOnlinePlayers()) {
            if (staff.hasPermission("linga.alerts") && !muted.contains(staff.getUniqueId())) {
                staff.sendMessage(Component.text(message, NamedTextColor.RED));
            }
        }
    }

    /** Flags only after {@code needed} hits with less than two seconds between them. */
    public void repeated(Player player, String check, String detail, int needed) {
        long now = System.currentTimeMillis();
        long[] s = streaks.computeIfAbsent(player.getUniqueId() + check, k -> new long[2]);
        s[0] = now - s[1] < 2000 ? s[0] + 1 : 1;
        s[1] = now;
        if (s[0] >= needed) {
            s[0] = 0;
            flag(player, check, detail);
        }
    }

    public boolean toggle(UUID id) {
        if (muted.remove(id)) return true;
        muted.add(id);
        return false;
    }

    public Map<String, Integer> history(UUID id) {
        return history.getOrDefault(id, Map.of());
    }
}
