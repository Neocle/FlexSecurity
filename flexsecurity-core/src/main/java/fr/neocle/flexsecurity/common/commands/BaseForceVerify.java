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
import fr.neocle.flexsecurity.utils.CodeGenerator;
import fr.neocle.flexsecurity.utils.EmbedUtil;
import fr.neocle.flexsecurity.utils.WebhookUtil;

public abstract class BaseForceVerify {
    protected final DatabaseManager databaseManager;
    protected final PlatformAdapter platformAdapter;
    protected final VerificationBot discordBot;

    public BaseForceVerify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.databaseManager = databaseManager;
        this.platformAdapter = platformAdapter;
        this.discordBot = discordBot;
    }

    public void execute(PlatformCommandSender sender, String[] args) {
        if (!hasPermission(sender)) {
            sender.sendMessage(getFormattedMessage("commands.force-verify.no-permission"));
            return;
        }

        if (args.length != 2) {
            sender.sendMessage(getFormattedMessage("commands.force-verify.usage"));
            return;
        }

        String playerIdentifier = args[0];
        String discordUserId = args[1];

        Optional<UUID> optionalUUID = convertPlayerNameToUUID(playerIdentifier);
        String playerName = playerIdentifier;

        if (optionalUUID.isPresent()) {
            playerIdentifier = optionalUUID.get().toString();
            PlatformPlayer player = platformAdapter.getPlayer(optionalUUID.get());
            if (player != null) {
                playerName = player.getName();
            }
        }

        String code = CodeGenerator.generateCode(6);

        if (!databaseManager.getVerificationCodesDao().isVerified(code)) {
            if (!databaseManager.getVerificationCodesDao().isCodeAssociatedWithUser(discordUserId)) {
                databaseManager.getVerificationCodesDao().storeCode(code, discordUserId);
                databaseManager.getVerificationCodesDao().associateCodeWithPlayer(code, playerIdentifier);

                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("player", playerName);
                placeholders.put("discord_id", discordUserId);
                String successMessage = getFormattedMessage("commands.force-verify.success", placeholders);
                sender.sendMessage(successMessage);

                discordBot.assignVerificationRole(code);

                if (ConfigManager.getConfigBool("hooks.discordsrv")) {
                    Optional<UUID> uuidOpt = convertPlayerNameToUUID(playerName);
                    if (uuidOpt.isPresent()) {
                        UUID uuid = uuidOpt.get();
                        PlatformPlayer platformPlayer = platformAdapter.getPlayer(uuid);
                        platformAdapter.linkDiscord(platformPlayer, uuid.toString(), discordUserId);
                    }
                }

                sendForceVerifySuccessWebhook(playerName, discordBot.getForceVerifyWebhookURL(), sender.getName(), discordUserId);
            } else {
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("discord_id", discordUserId);
                String alreadyVerifiedMessage = getFormattedMessage("commands.force-verify.already-verified", placeholders);
                sender.sendMessage(alreadyVerifiedMessage);
            }
        } else {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", playerName);
            placeholders.put("discord_id", discordUserId);
            String failedMessage = getFormattedMessage("commands.force-verify.failed", placeholders);
            sender.sendMessage(failedMessage);
        }
    }

    public boolean hasPermission(PlatformCommandSender sender) {
        return sender.hasPermission("flexsecurity.verification.admin") || sender.isConsole();
    }

    private Optional<UUID> convertPlayerNameToUUID(String playerName) {
        PlatformPlayer player = platformAdapter.getPlayer(playerName);
        return player != null ? Optional.of(player.getUUID()) : Optional.empty();
    }

    private String getFormattedMessage(String key) {
        String prefix = LanguageManager.getMessageString("plugin-prefix");
        String message = LanguageManager.getMessageString(key);

        if (!prefix.isEmpty()) {
            return prefix + " " + message;
        }
        return message;
    }

    private String getFormattedMessage(String key, Map<String, String> placeholders) {
        String prefix = LanguageManager.getMessageString("plugin-prefix");
        String message = LanguageManager.getMessageString(key, placeholders);

        if (!prefix.isEmpty()) {
            return prefix + " " + message;
        }
        return message;
    }

    private void sendForceVerifySuccessWebhook(String playerName, String webhookUrl, String source, String discordUserId) {
        if (webhookUrl != null && !webhookUrl.isBlank()) {
            WebhookUtil webhook = new WebhookUtil(webhookUrl)
                    .setUsername(WebhooksManager.getString("force-verify.username"))
                    .setAvatarUrl(WebhooksManager.getString("force-verify.avatar-url"));

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("source", source);
            placeholders.put("player", playerName);
            placeholders.put("discord_id", discordUserId != null ? discordUserId : "N/A");

            Map<String, Object> embedConfig = WebhooksManager.getSection("force-verify.embed");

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