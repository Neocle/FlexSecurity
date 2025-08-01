package fr.neocle.flexsecurity.common.commands;

import java.io.IOException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.common.platform.PlatformCommandSender;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.configs.WebhooksManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.database.models.SessionInfo;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.utils.EmbedUtil;
import fr.neocle.flexsecurity.utils.WebhookUtil;

public abstract class BaseTwoFa {
    protected final DatabaseManager databaseManager;
    protected final ConcurrentHashMap<UUID, Boolean> frozenPlayers;
    protected final PlatformAdapter platformAdapter;
    protected final VerificationBot discordBot;

    public BaseTwoFa(DatabaseManager databaseManager, ConcurrentHashMap<UUID, Boolean> frozenPlayers,
                     PlatformAdapter platformAdapter, VerificationBot discordBot) {
        this.databaseManager = databaseManager;
        this.frozenPlayers = frozenPlayers;
        this.platformAdapter = platformAdapter;
        this.discordBot = discordBot;
    }

    public void execute(PlatformCommandSender sender, String[] args) {
        if (!sender.isPlayer()) {
            sender.sendMessage(LanguageManager.getFormattedMessage("commands.player-only"));
            return;
        }

        PlatformPlayer player = (PlatformPlayer) sender;
        executeAsPlayer(player, args);
    }

    private void executeAsPlayer(PlatformPlayer player, String[] args) {
        String playerUuid = player.getUUID().toString();
        String serverName = player.getCurrentServer();

        if (args.length == 0) {
            showSessionInfo(player, playerUuid);
            return;
        }

        if (args.length != 1) {
            player.sendMessage(LanguageManager.getFormattedMessage("commands.two-fa.usage"));
            return;
        }

        String code = args[0];

        if (databaseManager.getTwoFaSessionsDao().is2faSessionValid(playerUuid)) {
            player.sendMessage(LanguageManager.getFormattedMessage("commands.two-fa.already-authenticated"));
            return;
        }

        Long timestamp = Instant.now().getEpochSecond() + 10800;

        if (databaseManager.getTwoFaCodesDao().validate2faCode(code, playerUuid) && code.equals(databaseManager.getTwoFaCodesDao().get2faCodeForPlayer(playerUuid))) {
            databaseManager.getTwoFaCodesDao().remove2faCode(playerUuid, code);
            databaseManager.getTwoFaSessionsDao().create2faSession(playerUuid);
            frozenPlayers.remove(player.getUUID());

            PlatformPlayer platformPlayer = platformAdapter.getPlayer(player.getUUID());

            platformAdapter.unfreezePlayer(platformPlayer, playerUuid);

            send2faSuccessWebhook(code, player.getName(), discordBot.get2FAWebhookUrl(),
                    databaseManager.getVerificationCodesDao().getDiscordUserIdByUUID(playerUuid), timestamp);

            player.sendMessage(LanguageManager.getFormattedMessage("commands.two-fa.success"));
        } else {
            player.sendMessage(LanguageManager.getFormattedMessage("commands.two-fa.invalid-code"));
        }
    }

    private void showSessionInfo(PlatformPlayer player, String playerUuid) {
        boolean hasValidSession = databaseManager.getTwoFaSessionsDao().is2faSessionValid(playerUuid);
        SessionInfo sessionInfo = databaseManager.getTwoFaSessionsDao().get2faSessionInfo(playerUuid);
        boolean isFrozen = player.getUUID() != null &&
                databaseManager.getVerificationCodesDao().getDiscordUserIdByUUID(playerUuid) != null &&
                !hasValidSession;
        String pendingCode = databaseManager.getTwoFaCodesDao().get2faCodeForPlayer(playerUuid);

        Map<String, String> placeholders = new HashMap<>();

        if (hasValidSession && sessionInfo != null) {
            placeholders.put("status_text", LanguageManager.getMessageString("commands.two-fa.templates.status-authenticated"));

            long remainingTime = sessionInfo.getExpirationTime() - Instant.now().getEpochSecond();
            long remainingHours = remainingTime / 3600;
            long remainingMinutes = (remainingTime % 3600) / 60;

            Map<String, String> sessionDetailsPlaceholders = new HashMap<>();
            sessionDetailsPlaceholders.put("timestamp", formatTimestamp(sessionInfo.getStartTime()));
            sessionDetailsPlaceholders.put("hours", String.valueOf(remainingHours));
            sessionDetailsPlaceholders.put("minutes", String.valueOf(remainingMinutes));

            placeholders.put("session_details",
                    LanguageManager.getMessageString("commands.two-fa.templates.session-details-authenticated", sessionDetailsPlaceholders));

            placeholders.put("instructions",
                    LanguageManager.getMessageString("commands.two-fa.templates.instructions-authenticated"));
        } else {
            placeholders.put("status_text", LanguageManager.getMessageString("commands.two-fa.templates.status-not-authenticated"));

            String pendingCodeLine;
            if (pendingCode != null) {
                pendingCodeLine = LanguageManager.getMessageString("commands.two-fa.templates.pending-code-yes");
            } else {
                pendingCodeLine = LanguageManager.getMessageString("commands.two-fa.templates.pending-code-none");
            }

            Map<String, String> sessionDetailsPlaceholders = new HashMap<>();
            sessionDetailsPlaceholders.put("pending_code_line", pendingCodeLine);

            if (isFrozen) {
                placeholders.put("session_details",
                        LanguageManager.getMessageString("commands.two-fa.templates.session-details-frozen", sessionDetailsPlaceholders));
            } else {
                placeholders.put("session_details",
                        LanguageManager.getMessageString("commands.two-fa.templates.session-details-not-frozen", sessionDetailsPlaceholders));
            }

            placeholders.put("instructions",
                    LanguageManager.getMessageString("commands.two-fa.templates.instructions-not-authenticated"));
        }

        String discordId = databaseManager.getVerificationCodesDao().getDiscordUserIdByUUID(playerUuid);
        boolean hasRequiredRole = discordId != null && discordBot.hasRole(discordId, discordBot.getRoleId());

        placeholders.put("discord_status",
                discordId != null ?
                        LanguageManager.getMessageString("commands.two-fa.templates.discord-verified") :
                        LanguageManager.getMessageString("commands.two-fa.templates.discord-not-verified"));

        placeholders.put("role_status",
                hasRequiredRole ?
                        LanguageManager.getMessageString("commands.two-fa.templates.role-has") :
                        LanguageManager.getMessageString("commands.two-fa.templates.role-missing"));

        String completeMessage = LanguageManager.getFormattedMessage("commands.two-fa.session-info", placeholders);

        player.sendMessage(completeMessage);
    }

    private String formatTimestamp(long epochSeconds) {
        Instant instant = Instant.ofEpochSecond(epochSeconds);
        return instant.toString().replace("T", " ").replace("Z", " UTC");
    }

    private void send2faSuccessWebhook(String code, String playerName, String webhookUrl, String discordUserIdentifier, Long timestamp) {
        if (webhookUrl != null && !webhookUrl.isBlank()) {
            WebhookUtil webhook = new WebhookUtil(webhookUrl)
                    .setUsername(WebhooksManager.getString("two-fa.username"))
                    .setAvatarUrl(WebhooksManager.getString("two-fa.avatar-url"));

            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("code", code);
            placeholders.put("player", playerName);
            placeholders.put("discord_user", discordUserIdentifier != null ? "<@" + discordUserIdentifier + ">" : "N/A");
            placeholders.put("timestamp", timestamp.toString());

            Map<String, Object> embedConfig = WebhooksManager.getSection("two-fa.embed");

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