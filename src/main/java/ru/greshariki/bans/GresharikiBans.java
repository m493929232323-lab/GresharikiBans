package ru.greshariki.bans;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import ru.greshariki.bans.command.AdminCommands;
import ru.greshariki.bans.command.RegularCommands;
import ru.greshariki.bans.command.TabComplete;
import ru.greshariki.bans.listener.JoinListener;
import ru.greshariki.bans.listener.MuteListener;
import ru.greshariki.bans.permission.CooldownManager;
import ru.greshariki.bans.punishment.PunishmentManager;
import ru.greshariki.bans.punishment.PunishmentService;

public class GresharikiBans extends JavaPlugin {

    private static GresharikiBans instance;

    private PunishmentManager manager;
    private PunishmentService service;

    public static GresharikiBans getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        try {
            manager = new PunishmentManager(openConnection(), isMysql());
        } catch (SQLException e) {
            getLogger().severe("Не удалось открыть базу данных: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        CooldownManager cooldowns = new CooldownManager();
        service = new PunishmentService(this, manager, cooldowns);

        RegularCommands regular = new RegularCommands(this, service);
        AdminCommands admin = new AdminCommands(this, service);
        TabComplete tab = new TabComplete(this);

        String[] regularCmds = {"ban", "banip", "unban", "unbanip", "kick", "mute", "unmute", "warn", "unwarn"};
        String[] adminCmds = {"gban", "gbanip", "gunban", "gmute", "gunmute", "gtempban", "gtempmute", "gkick", "gwarn", "gunwarn"};

        for (String name : regularCmds) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) {
                cmd.setExecutor(regular);
                cmd.setTabCompleter(tab);
            }
        }
        for (String name : adminCmds) {
            PluginCommand cmd = getCommand(name);
            if (cmd != null) {
                cmd.setExecutor(admin);
                cmd.setTabCompleter(tab);
            }
        }

        getServer().getPluginManager().registerEvents(new JoinListener(this), this);
        getServer().getPluginManager().registerEvents(new MuteListener(this), this);

        // Раз в минуту снимаем истёкшие наказания
        getServer().getScheduler().runTaskTimer(this, () -> manager.expireAll(), 20L * 60, 20L * 60);

        getLogger().info("GresharikiBans запущен. Обычные команды + g-команды готовы.");
    }

    public PunishmentManager getManager() {
        return manager;
    }

    private boolean isMysql() {
        return "mysql".equalsIgnoreCase(getConfig().getString("storage.type", "sqlite"));
    }

    private Connection openConnection() throws SQLException {
        if (isMysql()) {
            String host = getConfig().getString("storage.mysql.host", "localhost");
            int port = getConfig().getInt("storage.mysql.port", 3306);
            String db = getConfig().getString("storage.mysql.database", "gresharikibans");
            String user = getConfig().getString("storage.mysql.user", "root");
            String pass = getConfig().getString("storage.mysql.password", "");
            return DriverManager.getConnection(
                    "jdbc:mariadb://" + host + ":" + port + "/" + db + "?useUnicode=true&characterEncoding=utf8",
                    user, pass);
        }
        File dir = getDataFolder();
        if (!dir.exists()) {
            dir.mkdirs();
        }
        return DriverManager.getConnection("jdbc:sqlite:" + new File(dir, "punishments.db").getAbsolutePath());
    }
}
