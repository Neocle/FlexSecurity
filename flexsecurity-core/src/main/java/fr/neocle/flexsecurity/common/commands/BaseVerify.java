package fr.neocle.flexsecurity.common.commands;

import java.io.IOException;
import java.util.*;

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

public abstract class BaseVerify {
    protected final DatabaseManager databaseManager;
    protected final PlatformAdapter platformAdapter;
    protected final VerificationBot discordBot;

    public BaseVerify(DatabaseManager databaseManager, PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.databaseManager = databaseManager;
        this.platformAdapter = platformAdapter;
        this.discordBot = discordBot;
    }

    public void execute(PlatformCommandSender sender, String[] args) {
        if (!sender.isPlayer()) {
            sender.sendMessage(LanguageManager.getFormattedMessage("commands.player-only"));
            return;
        }

        if (args.length != 1) {
            sender.sendMessage(LanguageManager.getFormattedMessage("commands.verify.usage"));
            return;
        }

        String code = args[0];
        PlatformPlayer player = (PlatformPlayer) sender;
        String playerUuid = player.getUUID().toString();

        String existingCode = databaseManager.getVerificationCodesDao().getCodeForPlayer(playerUuid);
        if (existingCode != null) {
            player.sendMessage(LanguageManager.getFormattedMessage("commands.verify.already-verified"));
            return;
        }

        if (databaseManager.getVerificationCodesDao().validateCode(code)) {
            databaseManager.getVerificationCodesDao().associateCodeWithPlayer(code, playerUuid);

            player.sendMessage(LanguageManager.getFormattedMessage("commands.verify.success"));

            if (ConfigManager.getConfigBool("hooks.discordsrv")) {
                if (playerUuid != null) {
                    String discordUserId = databaseManager.getUserDao().findByPlayerUuid(playerUuid).getDiscordUserId();
                    PlatformPlayer platformPlayer = platformAdapter.getPlayer(player.getUUID());
                    platformAdapter.linkDiscord(platformPlayer, playerUuid, discordUserId);
                }
            }

            discordBot.assignVerificationRole(code);

            sendVerificationSuccessWebhook(player.getName(), code, discordBot.getVerifyWebhookURL());
        } else {
            player.sendMessage(LanguageManager.getFormattedMessage("commands.verify.invalid-code"));
        }
    }

    private void sendVerificationSuccessWebhook(String playerName, String code, String webhookUrl) {
        if (webhookUrl != null && !webhookUrl.isBlank()) {
            WebhookUtil webhook = new WebhookUtil(webhookUrl)
                    .setUsername(WebhooksManager.getString("verify.username"))
                    .setAvatarUrl(WebhooksManager.getString("verify.avatar-url"));

            String discordUserId = databaseManager.getVerificationCodesDao().getDiscordUserIdByCode(code);

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("player", playerName);
            placeholders.put("code", code);
            placeholders.put("discord_user", discordUserId != null ? discordUserId : "N/A");

            Map<String, Object> embedConfig = WebhooksManager.getSection("verify.embed");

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