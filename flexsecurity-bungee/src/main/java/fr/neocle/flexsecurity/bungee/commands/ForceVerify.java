package fr.neocle.flexsecurity.bungee.commands;

import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import fr.neocle.flexsecurity.bungee.platform.BungeeCommandSender;
import fr.neocle.flexsecurity.bungee.platform.BungeePlayer;
import fr.neocle.flexsecurity.common.commands.BaseForceVerify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class ForceVerify extends Command {
    private final BaseForceVerify baseForceVerify;

    public ForceVerify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super("forceverify");
        this.baseForceVerify = new BaseForceVerify(databaseManager, platformAdapter, discordBot) {};
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (sender instanceof ProxiedPlayer) {
            BungeePlayer player = new BungeePlayer((ProxiedPlayer) sender);
            baseForceVerify.execute(player, args);
        } else {
            BungeeCommandSender commandSender = new BungeeCommandSender(sender);
            baseForceVerify.execute(commandSender, args);
        }
    }
}