package ru.greshariki.bans.permission;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Проверка прав с поддержкой оффлайн-игроков через LuckPerms.
 */
public final class PermissionChecker {

    private PermissionChecker() {
    }

    public static boolean hasPermission(OfflinePlayer target, String node) {
        Player online = target.getPlayer();
        if (online != null) {
            return online.hasPermission(node);
        }
        LuckPerms lp = Bukkit.getServicesManager().load(LuckPerms.class);
        if (lp == null) {
            return false;
        }
        try {
            User user = lp.getUserManager().loadUser(target.getUniqueId()).get();
            if (user == null) {
                return false;
            }
            return user.getCachedData()
                    .getPermissionData(QueryOptions.nonContextual())
                    .checkPermission(node)
                    .asBoolean();
        } catch (Exception e) {
            return false;
        }
    }
}
