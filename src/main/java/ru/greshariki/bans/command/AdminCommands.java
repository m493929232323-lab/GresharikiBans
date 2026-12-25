package ru.greshariki.bans.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.punishment.PunishmentService;

import java.util.Locale;

/**
 * Административные g-команды: обходят иммунитет, лимиты и кулдауны.
 */
public class AdminCommands implements CommandExecutor {

    private final PunishmentService service;

    public AdminCommands(GresharikiBans plugin, PunishmentService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (label.toLowerCase(Locale.ROOT)) {
            case "gban" -> service.ban(sender, args, true, true, "usage.gban");
            case "gbanip" -> service.banIp(sender, args, true, true, "usage.gbanip");
            case "gunban" -> service.unban(sender, args, true);
            case "gmute" -> service.mute(sender, args, true, true, "usage.gmute");
            case "gunmute" -> service.unmute(sender, args, true);
            case "gtempban" -> service.ban(sender, args, true, false, "usage.gtempban");
            case "gtempmute" -> service.mute(sender, args, true, false, "usage.gtempmute");
            case "gkick" -> service.kick(sender, args, true);
            case "gwarn" -> service.warn(sender, args, true);
            case "gunwarn" -> service.unwarn(sender, args, true);
            default -> { return false; }
        }
        return true;
    }
}
