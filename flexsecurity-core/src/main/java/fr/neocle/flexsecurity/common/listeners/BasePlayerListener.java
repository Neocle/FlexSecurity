package fr.neocle.flexsecurity.common.listeners;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformPlayer;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.utils.CodeGenerator;
import okhttp3.internal.platform.Platform;

public abstract class BasePlayerListener {
    protected final DatabaseManager databaseManager;
    protected final VerificationBot discordBot;
    protected final PlatformAdapter platformAdapter;
    protected final Map<UUID, String> player2FACodes = new HashMap<>();
    protected final Set<UUID> pendingFreezePlayers = new HashSet<>();

    private final boolean twoFaEnabled = ConfigManager.getBoolean("2fa.enabled");

    public BasePlayerListener(DatabaseManager databaseManager, VerificationBot discordBot,
                              PlatformAdapter platformAdapter) {
        this.databaseManager = databaseManager;
        this.discordBot = discordBot;
        this.platformAdapter = platformAdapter;
    }

    public void handlePlayerJoin(PlatformPlayer player) {
        if (!twoFaEnabled) return;

        UUID playerUuid = player.getUUID();
        String discordUserId = databaseManager.getVerificationCodesDao().getDiscordUserIdByUUID(playerUuid.toString());

        if (discordUserId == null) return;
        if (databaseManager.getTwoFaSessionsDao().is2faSessionValid(playerUuid.toString())) return;

        if (discordBot.hasRole(discordUserId, discordBot.getRoleId())) {
            String code = CodeGenerator.generate2faCode(6);
            databaseManager.getTwoFaCodesDao().store2FaCode(code, playerUuid.toString());
            discordBot.send2FaCode(discordUserId, code);

            player2FACodes.put(playerUuid, code);
            pendingFreezePlayers.add(playerUuid);
        }
    }

    public void handleServerConnected(PlatformPlayer player, String serverName, boolean useDelay) {
        if (useDelay) {
            scheduleDelayedExecution(() -> executeServerConnectedLogic(player), 1000);
        } else {
            executeServerConnectedLogic(player);
        }
    }

    public void handleServerConnected(PlatformPlayer player, String serverName) {
        handleServerConnected(player, serverName, false);
    }

    private void executeServerConnectedLogic(PlatformPlayer player) {
        if (!twoFaEnabled) return;

        UUID playerUuid = player.getUUID();

        if (pendingFreezePlayers.remove(playerUuid)) {
            PlatformPlayer platformPlayer = platformAdapter.getPlayer(playerUuid);
            platformAdapter.freezePlayer(platformPlayer, playerUuid.toString());

            String message = LanguageManager.getFormattedMessage("code-sent-message");
            player.sendMessage(message);
        }
    }

    public void handlePlayerDisconnect(PlatformPlayer player) {
        UUID playerUuid = player.getUUID();

        String code = player2FACodes.remove(playerUuid);
        if (code != null) {
            databaseManager.getTwoFaCodesDao().remove2faCode(playerUuid.toString(), code);
        }

        PlatformPlayer platformPlayer = platformAdapter.getPlayer(playerUuid);

        platformAdapter.unfreezePlayer(platformPlayer, playerUuid.toString());
        pendingFreezePlayers.remove(playerUuid);
    }

    protected abstract void scheduleDelayedExecution(Runnable task, long delayMillis);
}
