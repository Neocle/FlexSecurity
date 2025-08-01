package fr.neocle.flexsecurity.velocity.platform;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.minimessage.MiniMessage;

import fr.neocle.flexsecurity.common.platform.PlatformCommandSender;

public class VelocityCommandSender implements PlatformCommandSender {
    private final CommandSource source;
    private final MiniMessage miniMessage;

    public VelocityCommandSender(CommandSource source) {
        this.source = source;
        this.miniMessage = MiniMessage.miniMessage();
    }

    @Override
    public String getName() {
        if (source instanceof Player) {
            return ((Player) source).getUsername();
        }
        return "CONSOLE";
    }

    @Override
    public boolean hasPermission(String permission) {
        return source.hasPermission(permission);
    }

    @Override
    public boolean isConsole() {
        return !(source instanceof Player);
    }

    @Override
    public boolean isPlayer() {
        return source instanceof Player;
    }

    @Override
    public void sendMessage(String message) {
        source.sendMessage(miniMessage.deserialize(message));
    }
}