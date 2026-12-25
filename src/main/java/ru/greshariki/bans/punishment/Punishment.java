package ru.greshariki.bans.punishment;

public class Punishment {

    public int id;
    public PunishmentType type;
    public String target;
    public String ip;
    public String issuer;
    public String reason;
    public long issuedAt;
    public long expiresAt;
    public boolean active;
    public boolean admin;

    public long remaining() {
        if (expiresAt < 0) return -1; // навсегда
        return Math.max(0, (expiresAt - System.currentTimeMillis()) / 1000);
    }
}
