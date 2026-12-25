package ru.greshariki.bans.util;

import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import ru.greshariki.bans.GresharikiBans;

public final class Messages {

    private Messages() {
    }

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static String msg(String key, String... placeholders) {
        String raw = GresharikiBans.getInstance().getConfig().getString("messages." + key, key);
        String prefix = color(GresharikiBans.getInstance().getConfig().getString("messages.prefix", ""));
        String m = raw.replace("{prefix}", prefix);
        m = color(m);
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            m = m.replace(placeholders[i], placeholders[i + 1]);
        }
        return m;
    }

    public static void send(CommandSender to, String key, String... placeholders) {
        to.sendMessage(msg(key, placeholders));
    }
}
