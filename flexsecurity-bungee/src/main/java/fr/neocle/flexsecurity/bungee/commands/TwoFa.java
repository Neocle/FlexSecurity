package fr.neocle.flexsecurity.bungee.commands;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import fr.neocle.flexsecurity.bungee.platform.BungeeCommandSender;
import fr.neocle.flexsecurity.bungee.platform.BungeePlayer;
import fr.neocle.flexsecurity.common.commands.BaseTwoFa;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class TwoFa extends Command {
    private final BaseTwoFa baseTwoFa;

    public TwoFa(DatabaseManager databaseManager, ConcurrentHashMap<UUID, Boolean> frozenPlayers,
                 PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super("2fa");
        this.baseTwoFa = new BaseTwoFa(databaseManager, frozenPlayers, platformAdapter, discordBot) {};
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (sender instanceof ProxiedPlayer) {
            BungeePlayer player = new BungeePlayer((ProxiedPlayer) sender);
            baseTwoFa.execute(player, args);
        } else {
            BungeeCommandSender commandSender = new BungeeCommandSender(sender);
            baseTwoFa.execute(commandSender, args);
        }
    }
}