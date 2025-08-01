package fr.neocle.flexsecurity.bukkit.platform;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import fr.neocle.flexsecurity.bukkit.utils.HooksUtil;
import github.scarsz.discordsrv.DiscordSRV;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.bukkit.FlexSecurityBukkit;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;

public class BukkitAdapter implements PlatformAdapter {
    private final FlexSecurityBukkit plugin;
    private final boolean isStandaloneMode;
    private final ConcurrentHashMap<UUID, Boolean> frozenPlayers;

    public BukkitAdapter(FlexSecurityBukkit plugin, boolean isStandaloneMode, ConcurrentHashMap<UUID, Boolean> frozenPlayers) {
        this.plugin = plugin;
        this.isStandaloneMode = isStandaloneMode;
        this.frozenPlayers = frozenPlayers;
    }

    @Override
    public PlatformPlayer getPlayer(String name) {
        Player player = Bukkit.getPlayer(name);
        return player != null ? new BukkitPlayer(player) : null;
    }

    @Override
    public PlatformPlayer getPlayer(UUID uuid) {
        Player player = Bukkit.getPlayer(uuid);
        return player != null ? new BukkitPlayer(player) : null;
    }

    @Override
    public void executeCommand(String command) {
        executeCommand(command, null);
    }

    @Override
    public void executeCommand(String command, String serverName) {
        if (!isStandaloneMode) {
            return;
        }

        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    @Override
    public void linkDiscord(PlatformPlayer platformPlayer, String uuid, String discordId) {
        if (!HooksUtil.isDiscordSrvLoaded()) return;

        try {
            UUID parsedUuid = UUID.fromString(uuid);
            if (discordId == null || discordId.isEmpty()) return;

            DiscordSRV.getPlugin().getAccountLinkManager().link(discordId, parsedUuid);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void unlinkDiscord(PlatformPlayer player, String uuid) {
        if (!HooksUtil.isDiscordSrvLoaded()) return;

        try {
            UUID parsedUuid = UUID.fromString(uuid);

            DiscordSRV.getPlugin().getAccountLinkManager().unlink(parsedUuid);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void freezePlayer(PlatformPlayer player, String uuid) {
        try {
            UUID parsedUuid = UUID.fromString(uuid);
            frozenPlayers.put(parsedUuid, true);
        } catch (IllegalArgumentException ignored) {
        }
    }

    @Override
    public void unfreezePlayer(PlatformPlayer player, String uuid) {
        try {
            UUID parsedUuid = UUID.fromString(uuid);
            frozenPlayers.remove(parsedUuid);
        } catch (IllegalArgumentException ignored) {
        }
    }
}