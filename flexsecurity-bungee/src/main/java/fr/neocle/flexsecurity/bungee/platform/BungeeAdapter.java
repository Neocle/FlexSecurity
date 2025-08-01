package fr.neocle.flexsecurity.bungee.platform;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import fr.neocle.flexsecurity.bungee.FlexSecurityBungee;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;

public class BungeeAdapter implements PlatformAdapter {
    private final ProxyServer proxy;
    private final FlexSecurityBungee plugin;

    public BungeeAdapter(ProxyServer proxy, FlexSecurityBungee plugin) {
        this.proxy = proxy;
        this.plugin = plugin;
    }

    @Override
    public PlatformPlayer getPlayer(String name) {
        ProxiedPlayer player = proxy.getPlayer(name);
        return player != null ? new BungeePlayer(player) : null;
    }

    @Override
    public PlatformPlayer getPlayer(UUID uuid) {
        ProxiedPlayer player = proxy.getPlayer(uuid);
        return player != null ? new BungeePlayer(player) : null;
    }

    @Override
    public void executeCommand(String command) {
        executeCommand(command, null);
    }

    @Override
    public void executeCommand(String command, String serverName) {
        plugin.sendCommandToBackend(command, serverName);
    }

    @Override
    public void linkDiscord(PlatformPlayer platformPlayer, String uuid, String discordId) {
        if (!(platformPlayer instanceof BungeePlayer bungeePlayer)) {
            return;
        }

        ProxiedPlayer player = bungeePlayer.getUnderlyingPlayer();
        if (player.getServer() == null) {
            return;
        }

        String message = "LINK:" + uuid + ":" + discordId;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        player.sendData("flexsecurity:discordsrv", data);
    }

    @Override
    public void unlinkDiscord(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof BungeePlayer bungeePlayer)) {
            return;
        }

        ProxiedPlayer player = bungeePlayer.getUnderlyingPlayer();
        String message = "UNLINK:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        player.getServer().sendData("flexsecurity:discordsrv", data);
    }

    @Override
    public void freezePlayer(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof BungeePlayer bungeePlayer)) {
            return;
        }

        ProxiedPlayer player = bungeePlayer.getUnderlyingPlayer();
        String message = "FREEZE:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        player.getServer().sendData("flexsecurity:freeze", data);
    }

    @Override
    public void unfreezePlayer(PlatformPlayer platformPlayer, String uuid) {
        if (!(platformPlayer instanceof BungeePlayer bungeePlayer)) {
            return;
        }

        ProxiedPlayer player = bungeePlayer.getUnderlyingPlayer();
        String message = "UNFREEZE:" + uuid;
        byte[] data = message.getBytes(StandardCharsets.UTF_8);

        player.getServer().sendData("flexsecurity:freeze", data);
    }
}