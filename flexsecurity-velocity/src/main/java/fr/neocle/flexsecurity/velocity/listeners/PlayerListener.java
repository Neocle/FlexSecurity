package fr.neocle.flexsecurity.velocity.listeners;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;

import fr.neocle.flexsecurity.common.listeners.BasePlayerListener;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.velocity.FlexSecurityVelocity;
import fr.neocle.flexsecurity.velocity.platform.VelocityPlayer;

public class PlayerListener extends BasePlayerListener {
    private final FlexSecurityVelocity plugin;
    private final ProxyServer proxyServer;

    public PlayerListener(DatabaseManager databaseManager, VerificationBot discordBot,
                          PlatformAdapter platformAdapter, FlexSecurityVelocity plugin,
                          ProxyServer proxyServer) {
        super(databaseManager, discordBot, platformAdapter);
        this.plugin = plugin;
        this.proxyServer = proxyServer;
    }

    @Subscribe
    public void onPlayerJoin(PostLoginEvent event) {
        Player velocityPlayer = event.getPlayer();
        VelocityPlayer platformPlayer = new VelocityPlayer(velocityPlayer);
        handlePlayerJoin(platformPlayer);
    }

    @Subscribe
    public void onServerConnected(ServerConnectedEvent event) {
        Player velocityPlayer = event.getPlayer();
        VelocityPlayer platformPlayer = new VelocityPlayer(velocityPlayer);

        String serverName = velocityPlayer.getCurrentServer()
                .map(connectedServer -> connectedServer.getServerInfo().getName())
                .orElse(null);

        handleServerConnected(platformPlayer, serverName, true);
    }

    @Subscribe
    public void onPlayerLeave(DisconnectEvent event) {
        Player velocityPlayer = event.getPlayer();
        VelocityPlayer platformPlayer = new VelocityPlayer(velocityPlayer);
        handlePlayerDisconnect(platformPlayer);
    }

    @Override
    protected void scheduleDelayedExecution(Runnable task, long delayMillis) {
        proxyServer.getScheduler().buildTask(plugin, task)
                .delay(delayMillis, TimeUnit.MILLISECONDS)
                .schedule();
    }
}