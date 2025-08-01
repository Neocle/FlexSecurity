package fr.neocle.flexsecurity.bukkit.listeners;

import fr.neocle.flexsecurity.bukkit.utils.HooksUtil;
import github.scarsz.discordsrv.DiscordSRV;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class DiscordSRVBridgeListener implements PluginMessageListener {

    public static final String DISCORDSRV_CHANNEL = "flexsecurity:discordsrv";

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player receiver, byte @NotNull [] messageBytes) {
        if (!channel.equalsIgnoreCase(DISCORDSRV_CHANNEL)) return;

        if (!HooksUtil.isDiscordSrvLoaded()) {
            return;
        }

        String message = new String(messageBytes, StandardCharsets.UTF_8);

        if (message.startsWith("LINK:")) {
            handleLink(receiver, message);
        } else if (message.startsWith("UNLINK:")) {
            handleUnlink(receiver, message);
        }
    }

    private void handleLink(Player receiver, String message) {
        String[] parts = message.split(":");
        if (parts.length != 3) {
            return;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }

        String discordId = parts[2];
        if (discordId.isEmpty()) {
            return;
        }

        DiscordSRV.getPlugin().getAccountLinkManager().link(discordId, uuid);
    }

    private void handleUnlink(Player receiver, String message) {
        String[] parts = message.split(":");
        if (parts.length != 2) {
            return;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }

        String linkedDiscordId = DiscordSRV.getPlugin().getAccountLinkManager().getDiscordId(uuid);
        if (linkedDiscordId == null) {
            return;
        }

        DiscordSRV.getPlugin().getAccountLinkManager().unlink(uuid);
    }
}
