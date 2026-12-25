package ru.greshariki.bans.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.punishment.Punishment;
import ru.greshariki.bans.util.Messages;
import ru.greshariki.bans.util.TimeParser;

import java.util.List;
import java.util.Locale;

public class MuteListener implements Listener {

    private final GresharikiBans plugin;

    public MuteListener(GresharikiBans plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Punishment mute = plugin.getManager().findActiveMute(event.getPlayer().getName());
        if (mute == null) return;
        event.setCancelled(true);
        sendMuteInfo(event.getPlayer(), mute);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Punishment mute = plugin.getManager().findActiveMute(event.getPlayer().getName());
        if (mute == null) return;

        String message = event.getMessage();
        String cmd = message.startsWith("/") ? message.substring(1) : message;
        if (cmd.contains(" ")) {
            cmd = cmd.substring(0, cmd.indexOf(' '));
        }
        cmd = cmd.toLowerCase(Locale.ROOT);

        // срезаем namespace: /chatty:msg -> msg
        int colon = cmd.indexOf(':');
        if (colon != -1) {
            cmd = cmd.substring(colon + 1);
        }

        List<String> blocked = plugin.getConfig().getStringList("muted-blocked-commands");
        if (!blocked.contains(cmd)) return; // команда не говорящая — мут её не трогает

        event.setCancelled(true);
        sendMuteInfo(event.getPlayer(), mute);
    }

    private void sendMuteInfo(Player player, Punishment mute) {
        if (mute.remaining() < 0) {
            player.sendMessage(Messages.msg("mute-active-permanent", "{reason}", mute.reason));
        } else {
            player.sendMessage(Messages.msg("mute-active", "{time}", TimeParser.format(mute.remaining())));
        }
    }
}
