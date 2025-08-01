package fr.neocle.flexsecurity.bungee.platform;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;

import fr.neocle.flexsecurity.common.platform.PlatformCommandSender;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class BungeeCommandSender implements PlatformCommandSender {
    private final CommandSender sender;

    public BungeeCommandSender(CommandSender sender) {
        this.sender = sender;
    }

    @Override
    public String getName() {
        return sender.getName();
    }

    @Override
    public void sendMessage(String message) {
        sender.sendMessage(LanguageManager.getBungeeMessageComponent(sender, message));
    }

    @Override
    public boolean hasPermission(String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public boolean isPlayer() {
        return sender instanceof ProxiedPlayer;
    }

    @Override
    public boolean isConsole() {
        return !isPlayer();
    }

    public CommandSender getBungeeSender() {
        return sender;
    }
}