package fr.neocle.flexsecurity.velocity.commands;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;

import fr.neocle.flexsecurity.common.commands.BaseUnverify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.velocity.platform.VelocityCommandSender;
import fr.neocle.flexsecurity.velocity.platform.VelocityPlayer;

public class Unverify extends BaseUnverify implements SimpleCommand {

    public Unverify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super(databaseManager, platformAdapter, discordBot);
    }

    @Override
    public void execute(Invocation invocation) {
        if (invocation.source() instanceof Player) {
            VelocityPlayer player = new VelocityPlayer((Player) invocation.source());
            execute(player, invocation.arguments());
        } else {
            VelocityCommandSender sender = new VelocityCommandSender(invocation.source());
            execute(sender, invocation.arguments());
        }
    }

    @Override
    public boolean hasPermission(Invocation invocation) {
        if (invocation.source() instanceof Player) {
            return ((Player) invocation.source()).hasPermission("flexsecurity.verification.admin");
        } else {
            return true;
        }
    }
}