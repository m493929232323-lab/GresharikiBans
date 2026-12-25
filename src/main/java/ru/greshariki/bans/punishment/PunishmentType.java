package ru.greshariki.bans.punishment;

public enum PunishmentType {
    BAN("ban"),
    BANIP("banip"),
    MUTE("mute"),
    WARN("warn");

    /** Имя базы для прав maxduration/cooldown. */
    public final String base;

    PunishmentType(String base) {
        this.base = base;
    }
}
