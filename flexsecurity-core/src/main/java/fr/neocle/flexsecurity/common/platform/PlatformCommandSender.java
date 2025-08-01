package fr.neocle.flexsecurity.common.platform;

public interface PlatformCommandSender {
    String getName();
    boolean hasPermission(String permission);
    boolean isConsole();
    boolean isPlayer();
    void sendMessage(String message);
}