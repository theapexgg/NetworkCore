package ir.naiolix.networkcore.api.network;

public enum NetworkChannel {
    CONTROL("control"),
    PLAYER_STATE("player-state"),
    PRIVATE_MESSAGE("private-message"),
    STAFF_CHAT("staff-chat"),
    ADMIN_CHAT("admin-chat"),
    STAFF_ALERT("staff-alert"),
    PUNISHMENT("punishment"),
    GRANT("grant"),
    REPORT("report"),
    BROADCAST("broadcast"),
    MAINTENANCE("maintenance"),
    CHAT("chat"),
    HEARTBEAT("heartbeat"),
    FRIENDS("friends");

    private final String key;

    NetworkChannel(String key) {
        this.key = key;
    }

    public String key() {
        return this.key;
    }
}
