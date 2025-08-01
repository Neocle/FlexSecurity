package fr.neocle.flexsecurity.velocity.commands;

import com.velocitypowered.api.command.SimpleCommand;

import fr.neocle.flexsecurity.common.commands.BaseForceVerify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.velocity.platform.VelocityCommandSender;

public class ForceVerify extends BaseForceVerify implements SimpleCommand {

    public ForceVerify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super(databaseManager, platformAdapter, discordBot);
    }

    @Override
    public void execute(Invocation invocation) {
        VelocityCommandSender sender = new VelocityCommandSender(invocation.source());
        execute(sender, invocation.arguments());
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        VelocityCommandSender sender = new VelocityCommandSender(invocation.source());
        return hasPermission(sender);
    }
}