package fr.neocle.flexsecurity.velocity.commands;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;

import fr.neocle.flexsecurity.common.commands.BaseTwoFa;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.velocity.platform.VelocityCommandSender;
import fr.neocle.flexsecurity.velocity.platform.VelocityPlayer;

public class TwoFa extends BaseTwoFa implements SimpleCommand {

    public TwoFa(DatabaseManager databaseManager, ConcurrentHashMap<UUID, Boolean> frozenPlayers,
                 PlatformAdapter platformAdapter, VerificationBot discordBot) {
        super(databaseManager, frozenPlayers, platformAdapter, discordBot);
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
}