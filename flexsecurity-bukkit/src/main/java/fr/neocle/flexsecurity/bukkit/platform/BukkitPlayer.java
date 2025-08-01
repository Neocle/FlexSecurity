package fr.neocle.flexsecurity.bukkit.platform;

import java.util.UUID;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class BukkitPlayer implements PlatformPlayer {
    private final Player player;
    private final MiniMessage miniMessage;

    public BukkitPlayer(Player player) {
        this.player = player;
        this.miniMessage = MiniMessage.miniMessage();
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
        player.sendMessage(miniMessage.deserialize(message));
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
        return "bukkit-server";
    }

    public Player getBukkitPlayer() {
        return player;
    }
}