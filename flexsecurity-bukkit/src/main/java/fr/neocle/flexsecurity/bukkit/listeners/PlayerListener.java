package fr.neocle.flexsecurity.bukkit.listeners;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import fr.neocle.flexsecurity.bukkit.FlexSecurityBukkit;
import fr.neocle.flexsecurity.bukkit.platform.BukkitPlayer;
import fr.neocle.flexsecurity.common.listeners.BasePlayerListener;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class PlayerListener extends BasePlayerListener implements Listener {
    private final FlexSecurityBukkit plugin;

    public PlayerListener(DatabaseManager databaseManager, VerificationBot discordBot,
                          PlatformAdapter platformAdapter, FlexSecurityBukkit plugin) {
        super(databaseManager, discordBot, platformAdapter);
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player bukkitPlayer = event.getPlayer();
        BukkitPlayer platformPlayer = new BukkitPlayer(bukkitPlayer);

        handlePlayerJoin(platformPlayer);
        handleServerConnected(platformPlayer, "bukkit-server");
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player bukkitPlayer = event.getPlayer();
        BukkitPlayer platformPlayer = new BukkitPlayer(bukkitPlayer);
        handlePlayerDisconnect(platformPlayer);
    }

    @Override
    public void scheduleDelayedExecution(Runnable task, long delayMillis) {}
}