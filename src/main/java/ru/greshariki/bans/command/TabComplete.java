package ru.greshariki.bans.command;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import ru.greshariki.bans.GresharikiBans;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Подсказки: имена игроков подставляет сам Bukkit, времена - из конфига.
 */
public class TabComplete implements TabCompleter {

    private static final Set<String> TIMED = Set.of(
            "ban", "banip", "mute", "gtempban", "gtempmute");

    private static final Set<String> UN_COMMANDS = Set.of(
            "unban", "unbanip", "unmute", "unwarn", "gunban", "gunmute", "gunwarn");

    private final GresharikiBans plugin;

    public TabComplete(GresharikiBans plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        String cmd = label.toLowerCase(Locale.ROOT);
        if (UN_COMMANDS.contains(cmd)) {
            return args.length == 1 ? Arrays.asList("<ник|ip>") : Arrays.asList();
        }
        if (TIMED.contains(cmd)) {
            if (args.length == 1) {
                return null; // Bukkit подставит ники игроков
            }
            if (args.length == 2) {
                return plugin.getConfig().getStringList("duration-tokens");
            }
            return Arrays.asList("<причина>");
        }
        if (args.length == 1) {
            return null;
        }
        return Arrays.asList("<причина>");
    }
}
