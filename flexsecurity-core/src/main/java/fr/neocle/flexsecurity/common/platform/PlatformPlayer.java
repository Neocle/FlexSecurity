package fr.neocle.flexsecurity.common.platform;

import java.util.UUID;

public interface PlatformPlayer extends PlatformCommandSender {
    String getName();
    UUID getUUID();
    String getCurrentServer();
    boolean hasPermission(String permission);
    void sendMessage(String message);
}