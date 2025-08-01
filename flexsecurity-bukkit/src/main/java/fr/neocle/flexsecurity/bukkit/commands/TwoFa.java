package fr.neocle.flexsecurity.bukkit.commands;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.bukkit.platform.BukkitCommandSender;
import fr.neocle.flexsecurity.bukkit.platform.BukkitPlayer;
import fr.neocle.flexsecurity.common.commands.BaseTwoFa;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class TwoFa implements CommandExecutor {
    private final BaseTwoFa baseTwoFa;

    public TwoFa(DatabaseManager databaseManager, ConcurrentHashMap<UUID, Boolean> frozenPlayers,
                 PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.baseTwoFa = new BaseTwoFa(databaseManager, frozenPlayers, platformAdapter, discordBot) {};
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            BukkitPlayer player = new BukkitPlayer((Player) sender);
            baseTwoFa.execute(player, args);
        } else {
            BukkitCommandSender commandSender = new BukkitCommandSender(sender);
            baseTwoFa.execute(commandSender, args);
        }
        return true;
    }
}