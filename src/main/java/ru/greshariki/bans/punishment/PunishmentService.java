package ru.greshariki.bans.punishment;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import ru.greshariki.bans.GresharikiBans;
import ru.greshariki.bans.permission.CooldownManager;
import ru.greshariki.bans.permission.DurationLimits;
import ru.greshariki.bans.permission.PermissionChecker;
import ru.greshariki.bans.util.Messages;
import ru.greshariki.bans.util.TimeParser;

import java.util.regex.Pattern;

/**
 * Вся логика выдачи и снятия наказаний.
 * Обычные команды проверяют иммунитет, лимит длительности и кулдаун.
 * g-команды обходят иммунитет и лимиты, кулдаунов между ними нет.
 */
public class PunishmentService {

    private static final Pattern IP = Pattern.compile("(\\d{1,3}\\.){3}\\d{1,3}");

    private final GresharikiBans plugin;
    private final PunishmentManager manager;
    private final CooldownManager cooldowns;

    public PunishmentService(GresharikiBans plugin, PunishmentManager manager, CooldownManager cooldowns) {
        this.plugin = plugin;
        this.manager = manager;
        this.cooldowns = cooldowns;
    }

    // ------------------------------------------------------------------
    // Баны
    // ------------------------------------------------------------------

    /** /ban <ник> <время|perm> <причина> | /gban <ник> <причина> | /gtempban <ник> <время> <причина> */
    public void ban(CommandSender sender, String[] args, boolean admin, boolean permanentOnly, String usageKey) {
        if (args.length < (permanentOnly ? 2 : 3)) {
            Messages.send(sender, usageKey);
            return;
        }
        String name = args[0];
        long seconds;
        if (permanentOnly) {
            seconds = TimeParser.PERMANENT;
        } else {
            seconds = TimeParser.parse(args[1]);
            if (seconds == TimeParser.INVALID) {
                Messages.send(sender, "invalid-time");
                return;
            }
        }
        String reason = joinReason(args, permanentOnly ? 1 : 2);
        if (reason.isEmpty()) {
            Messages.send(sender, "no-reason");
            return;
        }

        if (selfPunish(sender, name) || (!admin && targetImmune(sender, name))) {
            return;
        }

        if (!admin && !checkLimits(sender, "ban", seconds)) {
            return;
        }

        if (manager.findActive(PunishmentType.BAN, name) != null) {
            Messages.send(sender, "already-banned", "{player}", name);
            return;
        }

        Punishment p = create(sender, name, null, PunishmentType.BAN, seconds, reason, admin);
        manager.add(p);
        if (!admin) cooldowns.markUsed(sender, "ban");

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            online.kickPlayer(Messages.msg("banned-screen",
                    "{reason}", reason, "{issuer}", sender.getName(), "{time}", TimeParser.format(seconds)));
        }
        Messages.send(sender, "ban-success", "{player}", name, "{reason}", reason, "{time}", TimeParser.format(seconds));
        broadcast("broadcast-ban", name, sender.getName(), reason, seconds);
    }

    /** /banip <ник|ip> <время|perm> <причина> | /gbanip <ник|ip> <причина> */
    public void banIp(CommandSender sender, String[] args, boolean admin, boolean permanentOnly, String usageKey) {
        if (args.length < (permanentOnly ? 2 : 3)) {
            Messages.send(sender, usageKey);
            return;
        }
        String what = args[0];
        long seconds;
        if (permanentOnly) {
            seconds = TimeParser.PERMANENT;
        } else {
            seconds = TimeParser.parse(args[1]);
            if (seconds == TimeParser.INVALID) {
                Messages.send(sender, "invalid-time");
                return;
            }
        }
        String reason = joinReason(args, permanentOnly ? 1 : 2);
        if (reason.isEmpty()) {
            Messages.send(sender, "no-reason");
            return;
        }

        String ip;
        String targetName;
        if (IP.matcher(what).matches()) {
            ip = what;
            targetName = null;
        } else {
            Player online = Bukkit.getPlayerExact(what);
            if (online == null) {
                Messages.send(sender, "ip-player-offline", "{player}", what);
                return;
            }
            if (online.getAddress() == null) {
                Messages.send(sender, "ip-unavailable");
                return;
            }
            ip = online.getAddress().getAddress().getHostAddress();
            targetName = what;
        }

        if (!admin && targetName != null && targetImmune(sender, targetName)) {
            return;
        }

        if (!admin && !checkLimits(sender, "banip", seconds)) {
            return;
        }

        if (manager.findActiveBanIp(ip) != null) {
            Messages.send(sender, "already-banned", "{player}", ip);
            return;
        }

        Punishment p = create(sender, targetName == null ? ip : targetName, ip, PunishmentType.BANIP, seconds, reason, admin);
        manager.add(p);
        if (!admin) cooldowns.markUsed(sender, "banip");

        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (pl.getAddress() != null && ip.equals(pl.getAddress().getAddress().getHostAddress())) {
                pl.kickPlayer(Messages.msg("banned-screen",
                        "{reason}", reason, "{issuer}", sender.getName(), "{time}", TimeParser.format(seconds)));
            }
        }
        Messages.send(sender, "banip-success", "{ip}", ip, "{reason}", reason, "{time}", TimeParser.format(seconds));
        broadcast("broadcast-banip", ip, sender.getName(), reason, seconds);
    }

    // ------------------------------------------------------------------
    // Муты
    // ------------------------------------------------------------------

    /** /mute <ник> <время> <причина> | /gmute <ник> <причина> | /gtempmute <ник> <время> <причина> */
    public void mute(CommandSender sender, String[] args, boolean admin, boolean permanentOnly, String usageKey) {
        if (args.length < (permanentOnly ? 2 : 3)) {
            Messages.send(sender, usageKey);
            return;
        }
        String name = args[0];
        long seconds;
        if (permanentOnly) {
            seconds = TimeParser.PERMANENT;
        } else {
            seconds = TimeParser.parse(args[1]);
            if (seconds == TimeParser.INVALID) {
                Messages.send(sender, "invalid-time");
                return;
            }
        }
        String reason = joinReason(args, permanentOnly ? 1 : 2);
        if (reason.isEmpty()) {
            Messages.send(sender, "no-reason");
            return;
        }

        if (selfPunish(sender, name) || (!admin && targetImmune(sender, name))) {
            return;
        }

        if (!admin && !checkLimits(sender, "mute", seconds)) {
            return;
        }

        if (manager.findActive(PunishmentType.MUTE, name) != null) {
            Messages.send(sender, "already-muted", "{player}", name);
            return;
        }

        Punishment p = create(sender, name, null, PunishmentType.MUTE, seconds, reason, admin);
        manager.add(p);
        if (!admin) cooldowns.markUsed(sender, "mute");

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            Messages.send(online, "muted-notification", "{reason}", reason, "{time}", TimeParser.format(seconds));
        }
        Messages.send(sender, "mute-success", "{player}", name, "{reason}", reason, "{time}", TimeParser.format(seconds));
        broadcast("broadcast-mute", name, sender.getName(), reason, seconds);
    }

    // ------------------------------------------------------------------
    // Варны
    // ------------------------------------------------------------------

    /** /warn <ник> <причина> | /gwarn <ник> <причина> */
    public void warn(CommandSender sender, String[] args, boolean admin) {
        if (args.length < 2) {
            Messages.send(sender, "usage." + (admin ? "gwarn" : "warn"));
            return;
        }
        String name = args[0];
        String reason = joinReason(args, 1);
        if (reason.isEmpty()) {
            Messages.send(sender, "no-reason");
            return;
        }

        if (selfPunish(sender, name) || (!admin && targetImmune(sender, name))) {
            return;
        }

        if (!admin) {
            long rem = cooldowns.remaining(sender, "warn");
            if (rem > 0) {
                Messages.send(sender, "cooldown", "{time}", TimeParser.format(rem));
                return;
            }
        }

        Punishment p = create(sender, name, null, PunishmentType.WARN, TimeParser.PERMANENT, reason, admin);
        manager.add(p);
        if (!admin) cooldowns.markUsed(sender, "warn");

        int count = manager.activeWarnCount(name);
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            Messages.send(online, "warned-notification", "{reason}", reason, "{count}", String.valueOf(count));
        }
        Messages.send(sender, "warn-success", "{player}", name, "{reason}", reason, "{count}", String.valueOf(count));
        broadcast("broadcast-warn", name, sender.getName(), reason, TimeParser.PERMANENT);
    }

    // ------------------------------------------------------------------
    // Кики
    // ------------------------------------------------------------------

    /** /kick <ник> <причина> | /gkick <ник> <причина> */
    public void kick(CommandSender sender, String[] args, boolean admin) {
        if (args.length < 2) {
            Messages.send(sender, "usage." + (admin ? "gkick" : "kick"));
            return;
        }
        String name = args[0];
        String reason = joinReason(args, 1);
        if (reason.isEmpty()) {
            Messages.send(sender, "no-reason");
            return;
        }

        Player target = Bukkit.getPlayerExact(name);
        if (target == null) {
            Messages.send(sender, "player-not-found", "{player}", name);
            return;
        }

        if (selfPunish(sender, name) || (!admin && targetImmune(sender, name))) {
            return;
        }

        if (!admin) {
            long rem = cooldowns.remaining(sender, "kick");
            if (rem > 0) {
                Messages.send(sender, "cooldown", "{time}", TimeParser.format(rem));
                return;
            }
            cooldowns.markUsed(sender, "kick");
        }

        target.kickPlayer(Messages.msg("kicked-screen", "{reason}", reason, "{issuer}", sender.getName()));
        Messages.send(sender, "kick-success", "{player}", name, "{reason}", reason);
        broadcast("broadcast-kick", name, sender.getName(), reason, TimeParser.PERMANENT);
    }

    // ------------------------------------------------------------------
    // Снятия
    // ------------------------------------------------------------------

    /** /unban <ник|ip> | /gunban <ник|ip> - g-версия снимает любые баны */
    public void unban(CommandSender sender, String[] args, boolean adminCommand) {
        if (args.length < 1) {
            Messages.send(sender, "usage." + (adminCommand ? "gunban" : "unban"));
            return;
        }
        String what = args[0];
        Punishment active = IP.matcher(what).matches()
                ? manager.findActiveBanIp(what)
                : manager.findActive(PunishmentType.BAN, what);
        if (active == null) {
            Messages.send(sender, "not-banned", "{player}", what);
            return;
        }
        if (!adminCommand && active.admin) {
            Messages.send(sender, "admin-punishment-protected");
            return;
        }
        manager.deactivate(active.id);
        if (active.type == PunishmentType.BANIP) {
            Messages.send(sender, "unbanip-success", "{ip}", active.ip);
        } else {
            Messages.send(sender, "unban-success", "{player}", active.target);
        }
        broadcastUn(adminCommand ? "broadcast-unban" : "broadcast-unbanip", active, sender);
    }

    /** /unbanip <ip> */
    public void unbanIp(CommandSender sender, String[] args) {
        if (args.length < 1 || !IP.matcher(args[0]).matches()) {
            Messages.send(sender, "usage.unbanip");
            return;
        }
        Punishment active = manager.findActiveBanIp(args[0]);
        if (active == null) {
            Messages.send(sender, "not-banned", "{player}", args[0]);
            return;
        }
        if (active.admin) {
            Messages.send(sender, "admin-punishment-protected");
            return;
        }
        manager.deactivate(active.id);
        Messages.send(sender, "unbanip-success", "{ip}", active.ip);
        broadcastUn("broadcast-unbanip", active, sender);
    }

    /** /unmute <ник> | /gunmute <ник> - g-версия снимает любые муты */
    public void unmute(CommandSender sender, String[] args, boolean adminCommand) {
        if (args.length < 1) {
            Messages.send(sender, "usage." + (adminCommand ? "gunmute" : "unmute"));
            return;
        }
        Punishment active = manager.findActive(PunishmentType.MUTE, args[0]);
        if (active == null) {
            Messages.send(sender, "not-muted", "{player}", args[0]);
            return;
        }
        if (!adminCommand && active.admin) {
            Messages.send(sender, "admin-punishment-protected");
            return;
        }
        manager.deactivate(active.id);
        Messages.send(sender, "unmute-success", "{player}", active.target);
        broadcastUn("broadcast-unmute", active, sender);
    }

    /** /unwarn <ник> | /gunwarn <ник> - g-версия снимает любые варны */
    public void unwarn(CommandSender sender, String[] args, boolean adminCommand) {
        if (args.length < 1) {
            Messages.send(sender, "usage." + (adminCommand ? "gunwarn" : "unwarn"));
            return;
        }
        Punishment active = manager.findActive(PunishmentType.WARN, args[0]);
        if (active == null) {
            Messages.send(sender, "no-warns", "{player}", args[0]);
            return;
        }
        if (!adminCommand && active.admin) {
            Messages.send(sender, "admin-punishment-protected");
            return;
        }
        manager.deactivate(active.id);
        Messages.send(sender, "unwarn-success", "{player}", active.target);
        broadcastUn("broadcast-unwarn", active, sender);
    }

    // ------------------------------------------------------------------
    // Внутренние помощники
    // ------------------------------------------------------------------

    private Punishment create(CommandSender issuer, String target, String ip, PunishmentType type,
                              long seconds, String reason, boolean admin) {
        Punishment p = new Punishment();
        p.type = type;
        p.target = target;
        p.ip = ip;
        p.issuer = issuer.getName();
        p.reason = reason;
        p.issuedAt = System.currentTimeMillis();
        p.expiresAt = seconds == TimeParser.PERMANENT ? -1 : System.currentTimeMillis() + seconds * 1000;
        p.admin = admin;
        return p;
    }

    private boolean selfPunish(CommandSender sender, String name) {
        if (sender.getName().equalsIgnoreCase(name)) {
            Messages.send(sender, "self-punish");
            return true;
        }
        return false;
    }

    private boolean targetImmune(CommandSender sender, String name) {
        OfflinePlayer off = Bukkit.getPlayerExact(name);
        if (off == null) off = Bukkit.getOfflinePlayer(name);
        if (PermissionChecker.hasPermission(off, "gresharikibans.immune")) {
            Messages.send(sender, "immune", "{player}", name);
            return true;
        }
        return false;
    }

    /** true если лимиты пройдены */
    private boolean checkLimits(CommandSender sender, String base, long seconds) {
        long rem = cooldowns.remaining(sender, base);
        if (rem > 0) {
            Messages.send(sender, "cooldown", "{time}", TimeParser.format(rem));
            return false;
        }
        DurationLimits.Result limit = DurationLimits.maxAllowed(sender, base);
        if (!limit.allowed) {
            Messages.send(sender, "no-duration-perm");
            return false;
        }
        if (seconds == TimeParser.PERMANENT) {
            if (limit.maxSeconds != TimeParser.PERMANENT) {
                Messages.send(sender, "duration-limit", "{max}", limit.maxLabel);
                return false;
            }
        } else if (seconds > limit.maxSeconds) {
            Messages.send(sender, "duration-limit", "{max}", limit.maxLabel);
            return false;
        }
        return true;
    }

    private void broadcast(String key, String target, String issuer, String reason, long seconds) {
        if (!plugin.getConfig().getBoolean("broadcast.enabled", true)) return;
        String msg = Messages.msg(key,
                "{player}", target, "{issuer}", issuer, "{reason}", reason,
                "{time}", TimeParser.format(seconds));
        Bukkit.broadcastMessage(msg);
    }

    private void broadcastUn(String key, Punishment p, CommandSender issuer) {
        if (!plugin.getConfig().getBoolean("broadcast.enabled", true)) return;
        String who = p.type == PunishmentType.BANIP && p.ip != null ? p.ip : p.target;
        String msg = Messages.msg(key, "{player}", who, "{ip}", String.valueOf(p.ip), "{issuer}", issuer.getName());
        Bukkit.broadcastMessage(msg);
    }

    private static String joinReason(String[] args, int startIndex) {
        StringBuilder sb = new StringBuilder();
        for (int i = startIndex; i < args.length; i++) {
            if (i > startIndex) sb.append(' ');
            sb.append(args[i]);
        }
        return sb.toString();
    }
}
