package fr.neocle.flexsecurity.bukkit.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.bukkit.platform.BukkitCommandSender;
import fr.neocle.flexsecurity.bukkit.platform.BukkitPlayer;
import fr.neocle.flexsecurity.common.commands.BaseVerify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class Verify implements CommandExecutor {
    private final BaseVerify baseVerify;

    public Verify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.baseVerify = new BaseVerify(databaseManager, platformAdapter, discordBot) {};
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            BukkitPlayer player = new BukkitPlayer((Player) sender);
            baseVerify.execute(player, args);
        } else {
            BukkitCommandSender commandSender = new BukkitCommandSender(sender);
            baseVerify.execute(commandSender, args);
        }
        return true;
    }
}