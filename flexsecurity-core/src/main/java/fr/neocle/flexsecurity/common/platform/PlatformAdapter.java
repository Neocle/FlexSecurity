package fr.neocle.flexsecurity.common.platform;

import java.util.UUID;

public interface PlatformAdapter {
    PlatformPlayer getPlayer(String name);
    PlatformPlayer getPlayer(UUID uuid);
    void executeCommand(String command);
    void executeCommand(String command, String server);
    void linkDiscord(PlatformPlayer player, String uuid, String discordId);
    void unlinkDiscord(PlatformPlayer player, String uuid);
    void freezePlayer(PlatformPlayer player, String uuid);
    void unfreezePlayer(PlatformPlayer player, String uuid);
}