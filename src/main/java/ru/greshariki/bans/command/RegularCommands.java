package ru.greshariki.bans.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.punishment.PunishmentService;

import java.util.Locale;

/**
 * Обычные команды: с иммунитетом, лимитами длительности и кулдаунами.
 */
public class RegularCommands implements CommandExecutor {

    private final PunishmentService service;

    public RegularCommands(GresharikiBans plugin, PunishmentService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (label.toLowerCase(Locale.ROOT)) {
            case "ban" -> service.ban(sender, args, false, false, "usage.ban");
            case "banip" -> service.banIp(sender, args, false, false, "usage.banip");
            case "unban" -> service.unban(sender, args, false);
            case "unbanip" -> service.unbanIp(sender, args);
            case "kick" -> service.kick(sender, args, false);
            case "mute" -> service.mute(sender, args, false, false, "usage.mute");
            case "unmute" -> service.unmute(sender, args, false);
            case "warn" -> service.warn(sender, args, false);
            case "unwarn" -> service.unwarn(sender, args, false);
            default -> { return false; }
        }
        return true;
    }
}
