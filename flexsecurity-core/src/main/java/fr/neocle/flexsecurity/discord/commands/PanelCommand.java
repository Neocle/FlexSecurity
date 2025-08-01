package fr.neocle.flexsecurity.discord.commands;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Logger;

import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.discord.managers.CommandManager;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.utils.FileUpload;

import fr.neocle.flexsecurity.discord.BotConfig;
import fr.neocle.flexsecurity.discord.handlers.AttachmentHandler;
import fr.neocle.flexsecurity.discord.handlers.EmbedHandler;

public class PanelCommand implements CommandManager.SlashCommand {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private final EmbedHandler embedHandler;
    private final AttachmentHandler attachmentHandler;

    public PanelCommand(Path configDirectory) {
        this.embedHandler = new EmbedHandler();
        this.attachmentHandler = new AttachmentHandler(configDirectory);
    }

    public void execute(SlashCommandInteractionEvent event, JDA jda, BotConfig config) {
        if (!isAdmin(event.getUser().getId(), jda, config)) {
            event.reply(LanguageManager.getMessageString("slash-commands.no-permission")).setEphemeral(true).queue();
            return;
        }

        MessageEmbed embed = embedHandler.createVerificationEmbed();
        Button verifyButton = embedHandler.createVerificationButton();
        File attachmentFile = attachmentHandler.getAttachmentFile();

        if (attachmentFile != null) {
            event.getChannel().sendMessage("")
                    .addFiles(FileUpload.fromData(attachmentFile))
                    .queue(message -> {
                        event.getChannel().sendMessageEmbeds(embed)
                                .setActionRow(verifyButton)
                                .queue();
                    });
        } else if (attachmentHandler.isAttachmentUrl()) {
            String attachmentUrl = attachmentHandler.getAttachmentUrl();
            event.getChannel().sendMessage(attachmentUrl)
                    .queue(message -> {
                        event.getChannel().sendMessageEmbeds(embed)
                                .setActionRow(verifyButton)
                                .queue();
                    });
        } else {
            event.getChannel().sendMessageEmbeds(embed)
                    .setActionRow(verifyButton)
                    .queue();
        }

        event.reply(LanguageManager.getMessageString("slash-commands.panel.success")).setEphemeral(true).queue();
    }

    private boolean isAdmin(String userId, JDA jda, BotConfig config) {
        try {
            long discordUserId = Long.parseLong(userId);
            return jda.getGuildById(config.getGuildId())
                    .retrieveMemberById(discordUserId).complete()
                    .getRoles().stream()
                    .anyMatch(role -> role.getIdLong() == config.getAdminRoleId());
        } catch (Exception e) {
            logger.warning(LanguageManager.getMessageString("slash-commands.panel.permission-check-failed",
                    Map.of("user_id", userId)));
            return false;
        }
    }
}