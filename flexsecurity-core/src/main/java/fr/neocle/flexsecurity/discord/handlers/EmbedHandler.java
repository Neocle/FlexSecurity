package fr.neocle.flexsecurity.discord.handlers;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.neocle.flexsecurity.configs.LanguageManager;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.components.buttons.Button;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.utils.EmbedUtil;
import fr.neocle.flexsecurity.utils.WebhookUtil;

public class EmbedHandler {
    private static final Logger logger = Logger.getLogger("FlexSecurity");

    public MessageEmbed createVerificationEmbed() {
        Map<String, Object> embedConfig = ConfigManager.getSection("verification.embed");
        Map<String, String> placeholders = new HashMap<>();
        WebhookUtil.EmbedObject webhookEmbed = EmbedUtil.parseEmbed(embedConfig, placeholders);
        return convertToJDAEmbed(webhookEmbed);
    }

    public MessageEmbed createWhoIsEmbed(String configPath, Map<String, String> placeholders) {
        Map<String, Object> embedConfig = ConfigManager.getSection(configPath);

        String minecraftUsername = placeholders.get("minecraft_username");
        if (minecraftUsername == null || minecraftUsername.isBlank()) {
            embedConfig.put("description", LanguageManager.getMessageString("slash-commands.whois.not-verified-fallback"));
        }

        WebhookUtil.EmbedObject webhookEmbed = EmbedUtil.parseEmbed(embedConfig, placeholders);
        return convertToJDAEmbed(webhookEmbed);
    }


    public Button createVerificationButton() {
        String buttonText = (String) ConfigManager.getConfigValue("verification.embed.button.text");
        String buttonStyle = (String) ConfigManager.getConfigValue("verification.embed.button.style");

        if (buttonText == null || buttonText.trim().isEmpty()) {
            buttonText = "Verify";
        }

        if (buttonStyle == null || buttonStyle.trim().isEmpty()) {
            buttonStyle = "success";
        }

        switch (buttonStyle.toLowerCase()) {
            case "primary":
                return Button.primary("get_code", buttonText);
            case "secondary":
                return Button.secondary("get_code", buttonText);
            case "danger":
                return Button.danger("get_code", buttonText);
            case "success":
            default:
                return Button.success("get_code", buttonText);
        }
    }

    private MessageEmbed convertToJDAEmbed(WebhookUtil.EmbedObject webhookEmbed) {
        EmbedBuilder embedBuilder = new EmbedBuilder();

        if (webhookEmbed.getTitle() != null) {
            String titleUrl = webhookEmbed.getUrl();
            if (isValidUrl(titleUrl)) {
                embedBuilder.setTitle(webhookEmbed.getTitle(), titleUrl);
            } else {
                embedBuilder.setTitle(webhookEmbed.getTitle());
            }
        }

        if (webhookEmbed.getDescription() != null) {
            embedBuilder.setDescription(webhookEmbed.getDescription());
        }

        if (webhookEmbed.getColor() != null) {
            embedBuilder.setColor(webhookEmbed.getColor());
        }

        if (webhookEmbed.getTimestamp() != null) {
            try {
                embedBuilder.setTimestamp(Instant.parse(webhookEmbed.getTimestamp()));
            } catch (Exception e) {
                logger.warning(LanguageManager.getMessageString("system.discord.embed.timestamp-parsing-failed",
                        Map.of("timestamp", webhookEmbed.getTimestamp())));
                embedBuilder.setTimestamp(Instant.now());
            }
        }

        if (webhookEmbed.getFooter() != null) {
            String footerIconUrl = webhookEmbed.getFooter().getIconUrl();
            if (isValidUrl(footerIconUrl)) {
                embedBuilder.setFooter(webhookEmbed.getFooter().getText(), footerIconUrl);
            } else {
                embedBuilder.setFooter(webhookEmbed.getFooter().getText());
            }
        }

        if (webhookEmbed.getAuthor() != null) {
            String authorName = webhookEmbed.getAuthor().getName();
            String authorUrl = webhookEmbed.getAuthor().getUrl();
            String authorIconUrl = webhookEmbed.getAuthor().getIconUrl();

            if (authorName != null && !authorName.trim().isEmpty()) {
                String validAuthorUrl = isValidUrl(authorUrl) ? authorUrl : null;
                String validAuthorIconUrl = isValidUrl(authorIconUrl) ? authorIconUrl : null;
                embedBuilder.setAuthor(authorName, validAuthorUrl, validAuthorIconUrl);
            }
        }

        if (webhookEmbed.getThumbnail() != null) {
            String thumbnailUrl = webhookEmbed.getThumbnail().getUrl();
            if (isValidUrl(thumbnailUrl)) {
                embedBuilder.setThumbnail(thumbnailUrl);
            }
        }

        if (webhookEmbed.getImage() != null) {
            String imageUrl = webhookEmbed.getImage().getUrl();
            if (isValidUrl(imageUrl)) {
                embedBuilder.setImage(imageUrl);
            }
        }

        for (WebhookUtil.EmbedObject.Field field : webhookEmbed.getFields()) {
            embedBuilder.addField(field.getName(), field.getValue(), field.isInline());
        }

        return embedBuilder.build();
    }

    private boolean isValidUrl(String url) {
        return url != null && !url.trim().isEmpty() &&
                (url.startsWith("http://") || url.startsWith("https://"));
    }
}