package fr.neocle.flexsecurity.velocity.platform;

import java.util.UUID;

import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.minimessage.MiniMessage;

import fr.neocle.flexsecurity.common.platform.PlatformPlayer;

public class VelocityPlayer implements PlatformPlayer {
    private final Player player;
    private final MiniMessage miniMessage;

    public VelocityPlayer(Player player) {
        this.player = player;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public String getName() {
        return player.getUsername();
    }

    @Override
    public UUID getUUID() {
        return player.getUniqueId();
    }

    @Override
    public String getCurrentServer() {
        return player.getCurrentServer()
                .map(connectedServer -> connectedServer.getServerInfo().getName())
                .orElse(null);
    }

    @Override
    public boolean hasPermission(String permission) {
        return player.hasPermission(permission);
    }

    @Override
    public boolean isConsole() {
        return false;
    }

    @Override
    public boolean isPlayer() {
        return true;
    }

    @Override
    public void sendMessage(String message) {
        player.sendMessage(miniMessage.deserialize(message));
    }

    public Player getUnderlyingPlayer() {
        return player;
    }
}