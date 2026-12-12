package io.github.linga.check;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import io.github.linga.Alerts;
import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.player.*;
import org.bukkit.util.BoundingBox;

public final class BlockChecks implements Listener {
    private final Alerts alerts;
    private final Map<UUID, Long> digs = new HashMap<>(), throwsAt = new HashMap<>(), towers = new HashMap<>();

    public BlockChecks(Alerts alerts) {
        this.alerts = alerts;
    }

    private void reach(Player player, Block block, String check) {
        var range = player.getAttribute(Attribute.BLOCK_INTERACTION_RANGE);
        double max = (range == null ? 4.5 : range.getValue()) + 1.5;
        double distance = player.getEyeLocation().distance(block.getLocation().add(0.5, 0.5, 0.5));
        if (distance > max) alerts.flag(player, check, String.format("%.2f blocks", distance));
    }

    @EventHandler
    public void onDamage(BlockDamageEvent event) {
        digs.put(event.getPlayer().getUniqueId(), System.currentTimeMillis());
    }

    @EventHandler
    public void onSlot(PlayerItemHeldEvent event) {
        if (System.currentTimeMillis() - digs.getOrDefault(event.getPlayer().getUniqueId(), 0L) < 100) {
            alerts.repeated(event.getPlayer(), "AutoTool A", "switched as mining began", 3);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE) return;
        if (event.getBlock().getType().getHardness() < 0) {
            alerts.flag(player, "InstaBreak A", "broke an unbreakable block");
        }
        reach(player, event.getBlock(), "Reach B");
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block placed = event.getBlockPlaced(), against = event.getBlockAgainst();
        reach(player, placed, "Reach C");

        Material type = placed.getType();
        if ((against.getType().isAir() || against.isLiquid())
                && type != Material.LILY_PAD && type != Material.FROGSPAWN) {
            alerts.flag(player, "Scaffold E", "placed against air or liquid");
        }
        Location at = player.getLocation();
        float yaw = at.getYaw(), pitch = at.getPitch();
        if (pitch != 0 && pitch % 10 == 0 && yaw % 10 == 0) {
            alerts.repeated(player, "Scaffold B", "flat rotation", 3);
        }
        boolean under = placed.getX() == at.getBlockX() && placed.getZ() == at.getBlockZ()
                && placed.getY() < at.getY();
        if (!under) return;
        if (pitch < -20) alerts.repeated(player, "Scaffold C", "looking up", 2);
        if (against.getY() > placed.getY()) alerts.repeated(player, "Scaffold D", "placed downwards", 4);
        long now = System.currentTimeMillis();
        Long last = towers.put(player.getUniqueId(), now);
        if (last != null && now - last < 200) alerts.repeated(player, "Scaffold A", "fast tower", 4);
    }

    @EventHandler(ignoreCancelled = true)
    public void onThrow(PlayerLaunchProjectileEvent event) {
        long now = System.currentTimeMillis();
        Long last = throwsAt.put(event.getPlayer().getUniqueId(), now);
        if (last != null && now - last < 100) {
            alerts.repeated(event.getPlayer(), "FastUse A", (now - last) + " ms apart", 3);
        }
    }
}
