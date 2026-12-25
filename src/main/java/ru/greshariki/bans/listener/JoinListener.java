package ru.greshariki.bans.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLoginEvent;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.punishment.Punishment;
import ru.greshariki.bans.punishment.PunishmentType;
import ru.greshariki.bans.util.Messages;
import ru.greshariki.bans.util.TimeParser;

public class JoinListener implements Listener {

    private final GresharikiBans plugin;

    public JoinListener(GresharikiBans plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onLogin(PlayerLoginEvent event) {
        Punishment ban = plugin.getManager().findActive(PunishmentType.BAN, event.getPlayer().getName());
        if (ban == null && event.getAddress() != null) {
            ban = plugin.getManager().findActiveBanIp(event.getAddress().getHostAddress());
        }
        if (ban == null) {
            return;
        }
        event.disallow(PlayerLoginEvent.Result.KICK_BANNED, Messages.msg("banned-screen",
                "{reason}", ban.reason,
                "{issuer}", ban.issuer,
                "{time}", TimeParser.format(ban.remaining())));
    }
}
