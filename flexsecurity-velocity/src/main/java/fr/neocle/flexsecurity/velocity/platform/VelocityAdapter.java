package fr.neocle.flexsecurity.velocity.platform;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.velocity.FlexSecurityVelocity;

public class VelocityAdapter implements PlatformAdapter {
    private final ProxyServer server;
    private final FlexSecurityVelocity plugin;

    public static final MinecraftChannelIdentifier DISCORDSRV_CHANNEL =
            MinecraftChannelIdentifier.create("flexsecurity", "discordsrv");

    public static final MinecraftChannelIdentifier FREEZE_CHANNEL =
            MinecraftChannelIdentifier.create("flexsecurity", "freeze");

    public VelocityAdapter(ProxyServer server, FlexSecurityVelocity plugin) {
        this.server = server;
        this.plugin = plugin;
    }

    @Override
    public PlatformPlayer getPlayer(String name) {
        return server.getPlayer(name)
                .map(VelocityPlayer::new)
                .orElse(null);
    }

    @Override
    public PlatformPlayer getPlayer(UUID uuid) {
        return server.getPlayer(uuid)
                .map(VelocityPlayer::new)
                .orElse(null);
    }

    @Override
    public void executeCommand(String command) {
        plugin.sendCommandToBackend(command, null);
    }

    @Override
    public void executeCommand(String command, String server) {
        plugin.sendCommandToBackend(command, server);
    }

    @Override
    public void linkDiscord(PlatformPlayer platformPlayer, String uuid, String discordId) {
        if (!(platformPlayer instanceof VelocityPlayer velocityPlayer)) {
            return;
        }

        Player player = velocityPlayer.getUnderlyingPlayer();
        Optional<ServerConnection> serverConnection = player.getCurrentServer();
        if (serverConnection.isEmpty()) {
            return;
        }

        String message = "LINK:" + uuid + ":" + discordId;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        serverConnection.get().sendPluginMessage(DISCORDSRV_CHANNEL, data);
    }

    @Override
    public void unlinkDiscord(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof VelocityPlayer velocityPlayer)) {
            return;
        }

        Player player = velocityPlayer.getUnderlyingPlayer();
        Optional<ServerConnection> serverConnection = player.getCurrentServer();
        if (serverConnection.isEmpty()) {
            return;
        }

        String message = "UNLINK:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        serverConnection.get().sendPluginMessage(DISCORDSRV_CHANNEL, data);
    }

    @Override
    public void freezePlayer(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof VelocityPlayer velocityPlayer)) {
            return;
        }

        Player player = velocityPlayer.getUnderlyingPlayer();
        Optional<ServerConnection> serverConnection = player.getCurrentServer();
        if (serverConnection.isEmpty()) {
            return;
        }

        String message = "FREEZE:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        serverConnection.get().sendPluginMessage(FREEZE_CHANNEL, data);
    }

    @Override
    public void unfreezePlayer(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof VelocityPlayer velocityPlayer)) {
            return;
        }

        Player player = velocityPlayer.getUnderlyingPlayer();
        Optional<ServerConnection> serverConnection = player.getCurrentServer();
        if (serverConnection.isEmpty()) {
            return;
        }

        String message = "UNFREEZE:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        serverConnection.get().sendPluginMessage(FREEZE_CHANNEL, data);
    }
}