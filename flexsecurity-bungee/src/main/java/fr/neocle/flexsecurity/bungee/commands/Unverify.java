package fr.neocle.flexsecurity.bungee.commands;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import fr.neocle.flexsecurity.bungee.platform.BungeeCommandSender;
import fr.neocle.flexsecurity.bungee.platform.BungeePlayer;
import fr.neocle.flexsecurity.common.commands.BaseUnverify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class Unverify extends Command {
    private final BaseUnverify baseUnverify;

    public Unverify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super("unverify");
        this.baseUnverify = new BaseUnverify(databaseManager, platformAdapter, discordBot) {};
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (sender instanceof ProxiedPlayer) {
            BungeePlayer player = new BungeePlayer((ProxiedPlayer) sender);
            baseUnverify.execute(player, args);
        } else {
            BungeeCommandSender commandSender = new BungeeCommandSender(sender);
            baseUnverify.execute(commandSender, args);
        }
    }
}