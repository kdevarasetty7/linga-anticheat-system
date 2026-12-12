package io.github.linga;

import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

public final class LingaCommand implements CommandExecutor {
    private final Alerts alerts;
    private final RaidGuard raid;

    public LingaCommand(Alerts alerts, RaidGuard raid) {
        this.raid = raid;
        this.alerts = alerts;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("notify") && sender instanceof Player player) {
            sender.sendMessage("Alerts " + (alerts.toggle(player.getUniqueId()) ? "on" : "off"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("lockdown") && raid != null) {
            raid.setLockdown(args[1].equalsIgnoreCase("on"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("stats")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage("That player is not online.");
            } else {
                sender.sendMessage(target.getName() + " | client: " + target.getClientBrandName()
                        + " | flags since restart: " + alerts.history(target.getUniqueId()));
            }
        } else {
            sender.sendMessage("/linga help | notify | stats <player> | lockdown on|off");
        }
        return true;
    }
}
