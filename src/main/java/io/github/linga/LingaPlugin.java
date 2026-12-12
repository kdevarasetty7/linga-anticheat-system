package io.github.linga;

import io.github.linga.check.ReachCheck;
import io.github.linga.check.SpeedCheck;
import io.github.linga.check.AutoClickerCheck;
import io.github.linga.check.NukerCheck;
import io.github.linga.check.BlockChecks;
import io.github.linga.check.CombatChecks;
import io.github.linga.check.PlayerChecks;
import io.github.linga.check.ExtraChecks;
import io.github.linga.check.MovementChecks;
import org.bukkit.plugin.java.JavaPlugin;

public final class LingaPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        Alerts alerts = new Alerts();
        var manager = getServer().getPluginManager();
        RaidGuard raid = null;
        if (getConfig().getBoolean("raid.enabled")) {
            raid = new RaidGuard(this);
            manager.registerEvents(raid, this);
        }
        manager.registerEvents(new MovementChecks(this, alerts), this);
        manager.registerEvents(new ExtraChecks(alerts), this);
        manager.registerEvents(new CombatChecks(this, alerts), this);
        manager.registerEvents(new BlockChecks(alerts), this);
        manager.registerEvents(new PlayerChecks(this, alerts), this);
        getCommand("linga").setExecutor(new LingaCommand(alerts, raid));
        if (getConfig().getBoolean("checks.nuker.enabled")) {
            manager.registerEvents(new NukerCheck(this, alerts), this);
        }
        if (getConfig().getBoolean("checks.autoclicker.enabled")) {
            manager.registerEvents(new AutoClickerCheck(this, alerts), this);
        }
        if (getConfig().getBoolean("checks.speed.enabled")) {
            manager.registerEvents(new SpeedCheck(this, alerts), this);
        }
        if (getConfig().getBoolean("checks.reach.enabled")) {
            manager.registerEvents(new ReachCheck(this, alerts), this);
        }
    }
}
