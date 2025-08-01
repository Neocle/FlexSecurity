package fr.neocle.flexsecurity.database.models;

public class SessionInfo {
    private final String playerUuid;
    private final String code;
    private final long startTime;
    private final long expirationTime;

    public SessionInfo(String playerUuid, String code, long startTime, long expirationTime) {
        this.playerUuid = playerUuid;
        this.code = code;
        this.startTime = startTime;
        this.expirationTime = expirationTime;
    }

    public String getPlayerUuid() {
        return playerUuid;
    }

    public String getCode() {
        return code;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getExpirationTime() {
        return expirationTime;
    }
}