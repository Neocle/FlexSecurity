package fr.neocle.flexsecurity.bungee.listeners;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PostLoginEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

import fr.neocle.flexsecurity.bungee.FlexSecurityBungee;
import fr.neocle.flexsecurity.bungee.platform.BungeePlayer;
import fr.neocle.flexsecurity.common.listeners.BasePlayerListener;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class PlayerListener extends BasePlayerListener implements Listener {
    private final FlexSecurityBungee plugin;
    private final ProxyServer proxy;

    public PlayerListener(DatabaseManager databaseManager, VerificationBot discordBot,
                          PlatformAdapter platformAdapter, FlexSecurityBungee plugin,
                          ProxyServer proxy) {
        super(databaseManager, discordBot, platformAdapter);
        this.plugin = plugin;
        this.proxy = proxy;
    }

    @EventHandler
    public void onPlayerJoin(PostLoginEvent event) {
        ProxiedPlayer bungeePlayer = event.getPlayer();
        BungeePlayer platformPlayer = new BungeePlayer(bungeePlayer);
        handlePlayerJoin(platformPlayer);
    }

    @EventHandler
    public void onServerConnected(ServerConnectedEvent event) {
        ProxiedPlayer bungeePlayer = event.getPlayer();
        BungeePlayer platformPlayer = new BungeePlayer(bungeePlayer);

        String serverName = event.getServer().getInfo().getName();

        proxy.getScheduler().schedule(plugin, () -> {
            handleServerConnected(platformPlayer, serverName);
        }, 1, TimeUnit.SECONDS);
    }

    @EventHandler
    public void onPlayerLeave(PlayerDisconnectEvent event) {
        ProxiedPlayer bungeePlayer = event.getPlayer();
        BungeePlayer platformPlayer = new BungeePlayer(bungeePlayer);
        handlePlayerDisconnect(platformPlayer);
    }

    @Override
    protected void scheduleDelayedExecution(Runnable task, long delayMillis) {
        long delayTicks = delayMillis / 50;
        if (delayTicks <= 0) {
            delayTicks = 1;
        }
        proxy.getScheduler().schedule(
                plugin,
                task,
                delayTicks * 50L,
                TimeUnit.MILLISECONDS
        );
    }
}