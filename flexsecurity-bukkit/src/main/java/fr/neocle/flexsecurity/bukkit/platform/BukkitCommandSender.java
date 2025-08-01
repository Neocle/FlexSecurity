package fr.neocle.flexsecurity.bukkit.platform;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.common.platform.PlatformCommandSender;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class BukkitCommandSender implements PlatformCommandSender {
    private final CommandSender sender;
    private final MiniMessage miniMessage;

    public BukkitCommandSender(CommandSender sender) {
        this.sender = sender;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public String getName() {
        return sender.getName();
    }

    @Override
    public void sendMessage(String message) {
        sender.sendMessage(miniMessage.deserialize(message));
    }

    @Override
    public boolean hasPermission(String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public boolean isPlayer() {
        return sender instanceof Player;
    }

    @Override
    public boolean isConsole() {
        return !isPlayer();
    }

    public CommandSender getBukkitSender() {
        return sender;
    }
}