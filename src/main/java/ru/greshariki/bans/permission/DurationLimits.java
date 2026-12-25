package ru.greshariki.bans.permission;

import org.bukkit.command.CommandSender;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.util.TimeParser;

import java.util.List;

/**
 * Лимит длительности наказаний по правам:
 * gresharikibans.maxduration.<база>.<токен>.
 * Из всех совпавших прав берётся максимум; токен perm разрешает навсегда.
 */
public final class DurationLimits {

    private DurationLimits() {
    }

    public static class Result {
        public final boolean allowed;
        public final long maxSeconds;   // TimeParser.PERMANENT для perm
        public final String maxLabel;   // человекочитаемый токен

        Result(boolean allowed, long maxSeconds, String maxLabel) {
            this.allowed = allowed;
            this.maxSeconds = maxSeconds;
            this.maxLabel = maxLabel;
        }
    }

    public static Result maxAllowed(CommandSender sender, String base) {
        List<String> tokens = GresharikiBans.getInstance().getConfig().getStringList("duration-tokens");
        long best = Long.MIN_VALUE;
        String bestLabel = null;
        for (String token : tokens) {
            if (!sender.hasPermission("gresharikibans.maxduration." + base + "." + token)) {
                continue;
            }
            long secs = TimeParser.parse(token);
            if (secs == TimeParser.PERMANENT) {
                return new Result(true, TimeParser.PERMANENT, token);
            }
            if (secs >= 0 && secs > best) {
                best = secs;
                bestLabel = token;
            }
        }
        if (bestLabel == null) {
            return new Result(false, 0, null);
        }
        return new Result(true, best, bestLabel);
    }
}
