package fr.neocle.flexsecurity.bungee.platform;

import java.util.UUID;

import net.md_5.bungee.api.connection.ProxiedPlayer;

import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class BungeePlayer implements PlatformPlayer {
    private final ProxiedPlayer player;

    public BungeePlayer(ProxiedPlayer player) {
        this.player = player;
    }

    @Override
    public String getName() {
        return player.getName();
    }

    @Override
    public UUID getUUID() {
        return player.getUniqueId();
    }

    @Override
    public void sendMessage(String message) {
        player.sendMessage(LanguageManager.getBungeeMessageComponent(player, message));
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public boolean isPlayer() {
        return true;
    }

    @Override
    public boolean isConsole() {
        return false;
    }

    @Override
    public String getCurrentServer() {
        return player.getServer() != null ? player.getServer().getInfo().getName() : null;
    }

    public ProxiedPlayer getUnderlyingPlayer() {
        return player;
    }
}