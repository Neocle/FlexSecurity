package fr.neocle.flexsecurity.discord.commands;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import fr.neocle.flexsecurity.discord.managers.CommandManager;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;

import fr.neocle.flexsecurity.discord.BotConfig;
import fr.neocle.flexsecurity.discord.handlers.EmbedHandler;
import fr.neocle.flexsecurity.database.DatabaseManager;
import org.json.JSONObject;

public class WhoIsCommand implements CommandManager.SlashCommand {
    private final DatabaseManager databaseManager;
    private final EmbedHandler embedHandler;

    public WhoIsCommand(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
        this.embedHandler = new EmbedHandler();
    }

    public void execute(SlashCommandInteractionEvent event, JDA jda, BotConfig config) {
        OptionMapping userOption = event.getOption("user");
        if (userOption == null) {
            return;
        }

        User targetUser = userOption.getAsUser();
        MessageEmbed embed = createUserInfoEmbed(targetUser);

        event.replyEmbeds(embed).setEphemeral(true).queue();
    }

    private MessageEmbed createUserInfoEmbed(User user) {
        Map<String, String> placeholders = createPlaceholders(user);
        return embedHandler.createWhoIsEmbed("slash-commands.who-is.embed", placeholders);
    }

    private Map<String, String> createPlaceholders(User user) {
        Map<String, String> placeholders = new HashMap<>();

        fr.neocle.flexsecurity.database.models.User dbUser = databaseManager.getUserDao()
                .findByDiscordUserId(user.getId());

        String minecraftUsername = null;

        if (dbUser != null && dbUser.getPlayerUuid() != null) {
            minecraftUsername = uuidToUsername(dbUser.getPlayerUuid());
        }

        placeholders.put("minecraft_username", minecraftUsername != null ? minecraftUsername : "");
        placeholders.put("user_avatar", user.getAvatarUrl() != null ? user.getAvatarUrl() : user.getDefaultAvatarUrl());
        placeholders.put("username", user.getName());
        placeholders.put("display_name", user.getGlobalName() != null ? user.getGlobalName() : "None");
        placeholders.put("user_id", user.getId());
        placeholders.put("user_tag", user.getAsTag());
        placeholders.put("is_bot", user.isBot() ? "Yes" : "No");
        placeholders.put("is_system", user.isSystem() ? "Yes" : "No");

        OffsetDateTime creationTime = user.getTimeCreated();
        String formattedDate = creationTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        placeholders.put("creation_date", formattedDate);

        return placeholders;
    }

    public static String uuidToUsername(String uuid) {
        try {
            String trimmedUUID = uuid.replace("-", "");
            URL url = new URL("https://sessionserver.mojang.com/session/minecraft/profile/" + trimmedUUID);

            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");

            if (connection.getResponseCode() != 200) {
                return null;
            }

            BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder responseBuilder = new StringBuilder();
            String line;

            while ((line = in.readLine()) != null) {
                responseBuilder.append(line);
            }
            in.close();

            JSONObject responseJson = new JSONObject(responseBuilder.toString());
            return responseJson.getString("name");
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}