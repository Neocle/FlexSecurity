package fr.neocle.flexsecurity.common.commands;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.common.platform.PlatformCommandSender;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.configs.WebhooksManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.utils.EmbedUtil;
import fr.neocle.flexsecurity.utils.WebhookUtil;

public abstract class BaseUnverify {
    protected final DatabaseManager databaseManager;
    protected final PlatformAdapter platformAdapter;
    protected final VerificationBot discordBot;

    public BaseUnverify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.databaseManager = databaseManager;
        this.platformAdapter = platformAdapter;
        this.discordBot = discordBot;
    }

    public void execute(PlatformCommandSender sender, String[] args) {
        // Check permission first
        if (!hasPermission(sender)) {
            sender.sendMessage(LanguageManager.getFormattedMessage("commands.unverify.no-permission"));
            return;
        }

        if (args.length != 1) {
            sender.sendMessage(LanguageManager.getFormattedMessage("commands.unverify.usage"));
            return;
        }

        String identifier = args[0];
        String discordUserIdentifier = null;
        String playerName = identifier;

        Optional<UUID> optionalUUID = convertPlayerNameToUUID(identifier);

        if (optionalUUID.isPresent()) {
            identifier = optionalUUID.get().toString();
            discordUserIdentifier = databaseManager.getVerificationCodesDao().getDiscordUserIdByUUID(identifier);

            PlatformPlayer player = platformAdapter.getPlayer(optionalUUID.get());
            if (player != null) {
                playerName = player.getName();
            }
        }

        boolean success = databaseManager.getVerificationCodesDao().deleteUser(identifier);

        if (success) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", playerName);
            String successMessage = LanguageManager.getFormattedMessage("commands.unverify.success", placeholders);
            sender.sendMessage(successMessage);

            if (ConfigManager.getConfigBool("hooks.discordsrv")) {
                Optional<UUID> uuidOpt = convertPlayerNameToUUID(playerName);
                if (uuidOpt.isPresent()) {
                    UUID uuid = uuidOpt.get();
                    PlatformPlayer platformPlayer = platformAdapter.getPlayer(uuid);
                    platformAdapter.unlinkDiscord(platformPlayer, uuid.toString());
                }
            }

            discordBot.removeVerificationRole(discordUserIdentifier);

            sendUnverificationSuccessWebhook(playerName, discordBot.getUnverifyWebhookURL(),
                    discordUserIdentifier, sender.getName());
        } else {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("identifier", identifier);
            String failureMessage = LanguageManager.getFormattedMessage("commands.unverify.failed", placeholders);
            sender.sendMessage(failureMessage);
        }
    }

    public boolean hasPermission(PlatformCommandSender sender) {
        return sender.hasPermission("flexsecurity.verification.admin") || sender.isConsole();
    }

    private Optional<UUID> convertPlayerNameToUUID(String playerName) {
        PlatformPlayer player = platformAdapter.getPlayer(playerName);
        return player != null ? Optional.of(player.getUUID()) : Optional.empty();
    }

    private void sendUnverificationSuccessWebhook(String playerName, String webhookUrl, String discordUserIdentifier, String source) {
        if (webhookUrl != null && !webhookUrl.isBlank()) {
            WebhookUtil webhook = new WebhookUtil(webhookUrl)
                    .setUsername(WebhooksManager.getString("unverify.username"))
                    .setAvatarUrl(WebhooksManager.getString("unverify.avatar-url"));

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("source", source);
            placeholders.put("player", playerName);
            placeholders.put("discord_user", discordUserIdentifier != null ? "<@" + discordUserIdentifier + ">" : "N/A");

            Map<String, Object> embedConfig = WebhooksManager.getSection("unverify.embed");

            WebhookUtil.EmbedObject embed = EmbedUtil.parseEmbed(embedConfig, placeholders);

            webhook.addEmbed(embed);

            try {
                webhook.execute();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}