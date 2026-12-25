package ru.greshariki.bans.permission;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.util.TimeParser;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кулдауны обычных команд по правам:
 * gresharikibans.cooldown.<база>.<токен>.
 * Из всех совпавших прав берётся минимум (самый короткий кулдаун).
 */
public class CooldownManager {

    private final Map<UUID, Map<String, Long>> lastUse = new ConcurrentHashMap<>();

    /** @return 0 если можно действовать, иначе остаток ожидания в секундах */
    public long remaining(CommandSender sender, String base) {
        if (!(sender instanceof Player player)) return 0;
        List<String> tokens = GresharikiBans.getInstance().getConfig().getStringList("cooldown-tokens");
        long now = System.currentTimeMillis() / 1000;
        long minRemaining = -1;
        for (String token : tokens) {
            if (!player.hasPermission("gresharikibans.cooldown." + base + "." + token)) continue;
            long secs = TimeParser.parse(token);
            if (secs <= 0) continue;
            Map<String, Long> perPlayer = lastUse.get(player.getUniqueId());
            long last = perPlayer == null ? 0 : perPlayer.getOrDefault(base, 0L);
            long rem = last + secs - now;
            if (rem > 0 && (minRemaining < 0 || rem < minRemaining)) {
                minRemaining = rem;
            }
        }
        return Math.max(0, minRemaining);
    }

    public void markUsed(CommandSender sender, String base) {
        if (!(sender instanceof Player player)) return;
        lastUse.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>())
                .put(base, System.currentTimeMillis() / 1000);
    }
}
