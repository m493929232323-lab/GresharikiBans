package ru.greshariki.bans.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Парсер времени: 30m, 1h30m, 7d, 2w, perm.
 */
public final class TimeParser {

    public static final long PERMANENT = -1L;
    public static final long INVALID = -2L;

    private static final Pattern FULL = Pattern.compile("^(?:\\d+[smhdw])+$");
    private static final Pattern PART = Pattern.compile("(\\d+)([smhdw])");

    private TimeParser() {
    }

    /** @return длительность в секундах, PERMANENT = навсегда, INVALID = невалидно */
    public static long parse(String input) {
        if (input == null) return INVALID;
        String s = input.toLowerCase(Locale.ROOT);
        if (s.equals("perm") || s.equals("permanent") || s.equals("навсегда")) return PERMANENT;
        if (!FULL.matcher(s).matches()) return INVALID;
        long total = 0;
        Matcher m = PART.matcher(s);
        while (m.find()) {
            long n = Long.parseLong(m.group(1));
            switch (m.group(2)) {
                case "s" -> total += n;
                case "m" -> total += n * 60;
                case "h" -> total += n * 3600;
                case "d" -> total += n * 86400;
                case "w" -> total += n * 604800;
                default -> { return INVALID; }
            }
        }
        return total == 0 ? INVALID : total;
    }

    /** Красивый вывод длительности. */
    public static String format(long seconds) {
        if (seconds < 0) return "навсегда";
        long d = seconds / 86400; seconds %= 86400;
        long h = seconds / 3600; seconds %= 3600;
        long m = seconds / 60;
        long s = seconds % 60;
        StringBuilder b = new StringBuilder();
        if (d > 0) b.append(d).append("д ");
        if (h > 0) b.append(h).append("ч ");
        if (m > 0) b.append(m).append("м ");
        if (s > 0 || b.length() == 0) b.append(s).append("с");
        return b.toString().trim();
    }
}
