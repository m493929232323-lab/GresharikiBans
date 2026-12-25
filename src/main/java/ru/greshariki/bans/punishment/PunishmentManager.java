package ru.greshariki.bans.punishment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PunishmentManager {

    private final Connection connection;

    public PunishmentManager(Connection connection, boolean mysql) throws SQLException {
        this.connection = connection;
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS greshariki_punishments ("
                    + (mysql ? "id INTEGER PRIMARY KEY AUTO_INCREMENT" : "id INTEGER PRIMARY KEY AUTOINCREMENT")
                    + ", type VARCHAR(16) NOT NULL"
                    + ", target VARCHAR(64) NOT NULL"
                    + ", ip VARCHAR(64)"
                    + ", issuer VARCHAR(64) NOT NULL"
                    + ", reason VARCHAR(256) NOT NULL"
                    + ", issued_at INTEGER NOT NULL"
                    + ", expires_at INTEGER NOT NULL"
                    + ", active INTEGER NOT NULL DEFAULT 1"
                    + ", admin INTEGER NOT NULL DEFAULT 0)");
        }
    }

    public void add(Punishment p) {
        String sql = "INSERT INTO greshariki_punishments "
                + "(type, target, ip, issuer, reason, issued_at, expires_at, active, admin) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.type.name());
            ps.setString(2, p.target);
            ps.setString(3, p.ip);
            ps.setString(4, p.issuer);
            ps.setString(5, p.reason);
            ps.setLong(6, p.issuedAt);
            ps.setLong(7, p.expiresAt);
            ps.setInt(8, p.admin ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) p.id = rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: не удалось сохранить наказание", e);
        }
    }

    /** Последнее активное наказание данного типа по нику (с учётом истёкших). */
    public Punishment findActive(PunishmentType type, String name) {
        String sql = "SELECT * FROM greshariki_punishments "
                + "WHERE type=? AND LOWER(target)=? AND active=1 "
                + "ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, type.name());
            ps.setString(2, name.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                Punishment p = rs.next() ? read(rs) : null;
                if (p != null && p.expiresAt > 0 && p.expiresAt < System.currentTimeMillis()) {
                    deactivate(p.id);
                    return null;
                }
                return p;
            }
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: ошибка запроса", e);
        }
    }

    /** Последний активный бан по IP. */
    public Punishment findActiveBanIp(String ip) {
        String sql = "SELECT * FROM greshariki_punishments "
                + "WHERE type='BANIP' AND ip=? AND active=1 "
                + "ORDER BY id DESC LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, ip);
            try (ResultSet rs = ps.executeQuery()) {
                Punishment p = rs.next() ? read(rs) : null;
                if (p != null && p.expiresAt > 0 && p.expiresAt < System.currentTimeMillis()) {
                    deactivate(p.id);
                    return null;
                }
                return p;
            }
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: ошибка запроса", e);
        }
    }

    public Punishment findActiveMute(String name) {
        return findActive(PunishmentType.MUTE, name);
    }

    public int activeWarnCount(String name) {
        String sql = "SELECT COUNT(*) FROM greshariki_punishments "
                + "WHERE type='WARN' AND LOWER(target)=? AND active=1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: ошибка запроса", e);
        }
    }

    public void deactivate(int id) {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE greshariki_punishments SET active=0 WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: не удалось снять наказание", e);
        }
    }

    /** Снять все истёкшие наказания. @return сколько снято */
    public int expireAll() {
        try (PreparedStatement ps = connection.prepareStatement(
                "UPDATE greshariki_punishments SET active=0 "
                + "WHERE active=1 AND expires_at>0 AND expires_at<?")) {
            ps.setLong(1, System.currentTimeMillis());
            return ps.executeUpdate();
        } catch (SQLException e) {
            return 0;
        }
    }

    /** История наказаний игрока, от новых к старым. */
    public List<Punishment> history(String name, int limit) {
        String sql = "SELECT * FROM greshariki_punishments WHERE LOWER(target)=? "
                + "ORDER BY id DESC LIMIT " + Math.max(1, limit);
        List<Punishment> out = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name.toLowerCase(Locale.ROOT));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(read(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("GresharikiBans: ошибка запроса", e);
        }
        return out;
    }

    private Punishment read(ResultSet rs) throws SQLException {
        Punishment p = new Punishment();
        p.id = rs.getInt("id");
        p.type = PunishmentType.valueOf(rs.getString("type"));
        p.target = rs.getString("target");
        p.ip = rs.getString("ip");
        p.issuer = rs.getString("issuer");
        p.reason = rs.getString("reason");
        p.issuedAt = rs.getLong("issued_at");
        p.expiresAt = rs.getLong("expires_at");
        p.active = rs.getInt("active") == 1;
        p.admin = rs.getInt("admin") == 1;
        return p;
    }
}
