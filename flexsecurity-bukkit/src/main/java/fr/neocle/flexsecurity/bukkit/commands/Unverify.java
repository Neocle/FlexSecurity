package fr.neocle.flexsecurity.bukkit.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import fr.neocle.flexsecurity.bukkit.platform.BukkitCommandSender;
import fr.neocle.flexsecurity.bukkit.platform.BukkitPlayer;
import fr.neocle.flexsecurity.common.commands.BaseUnverify;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

public class Unverify implements CommandExecutor {
    private final BaseUnverify baseUnverify;

    public Unverify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.baseUnverify = new BaseUnverify(databaseManager, platformAdapter, discordBot) {};
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (sender instanceof Player) {
            BukkitPlayer player = new BukkitPlayer((Player) sender);
            baseUnverify.execute(player, args);
        } else {
            BukkitCommandSender commandSender = new BukkitCommandSender(sender);
            baseUnverify.execute(commandSender, args);
        }
        return true;
    }
}