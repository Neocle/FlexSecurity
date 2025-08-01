package fr.neocle.flexsecurity.discord.managers;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import fr.neocle.flexsecurity.discord.commands.PanelCommand;
import fr.neocle.flexsecurity.discord.commands.WhoIsCommand;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;

import fr.neocle.flexsecurity.discord.BotConfig;
import fr.neocle.flexsecurity.database.DatabaseManager;

public class CommandManager {
    private final Map<String, SlashCommand> commands;
    private final BotConfig config;
    private final JDA jda;

    public CommandManager(JDA jda, BotConfig config, DatabaseManager databaseManager, Path configDirectory) {
        this.jda = jda;
        this.config = config;
        this.commands = new HashMap<>();

        registerCommands(databaseManager, configDirectory);
    }

    private void registerCommands(DatabaseManager databaseManager, Path configDirectory) {
        commands.put(config.getPanelCommand(), new PanelCommand(configDirectory));
        commands.put(config.getWhoIsCommand(), new WhoIsCommand(databaseManager));
    }

    public void handleCommand(SlashCommandInteractionEvent event) {
        String commandName = event.getName();
        SlashCommand command = commands.get(commandName);

        if (command != null) {
            command.execute(event, jda, config);
        }
    }

    public interface SlashCommand {
        void execute(SlashCommandInteractionEvent event, JDA jda, BotConfig config);
    }
}