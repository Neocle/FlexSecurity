package fr.neocle.flexsecurity.bukkit.listeners;

import fr.neocle.flexsecurity.configs.LanguageManager;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

public class FreezeListener implements Listener, PluginMessageListener {
    private final ConcurrentHashMap<UUID, Boolean> frozenPlayers;
    private final Plugin plugin;

    public static final String CHANNEL = "flexsecurity:freeze";

    public FreezeListener(ConcurrentHashMap<UUID, Boolean> frozenPlayers, Plugin plugin) {
        this.frozenPlayers = frozenPlayers;
        this.plugin = plugin;
    }

    private boolean isFrozen(UUID uuid) {
        return frozenPlayers.containsKey(uuid);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        handleFrozenAction(event.getPlayer(), event, "freeze.cannot-move");
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        handleFrozenAction(event.getPlayer(), event, "freeze.cannot-place");
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        handleFrozenAction(event.getPlayer(), event, "freeze.cannot-break");
    }

    @EventHandler
    public void onCommandPreprocess(PlayerCommandPreprocessEvent event) {
        if (isFrozen(event.getPlayer().getUniqueId())) {
            String command = event.getMessage().toLowerCase();
            if (!command.startsWith("/2fa")) {
                event.setCancelled(true);
                event.getPlayer().sendMessage(LanguageManager.getMessageComponent("freeze.cannot-command"));
            }
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        frozenPlayers.remove(event.getPlayer().getUniqueId());
    }

    private void handleFrozenAction(Player player, Cancellable event, String messageKey) {
        if (isFrozen(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(LanguageManager.getMessageComponent(messageKey));
        }
    }

    @Override
    public void onPluginMessageReceived(@NotNull String channel, @NotNull Player receiver, byte @NotNull [] messageBytes) {
        if (!channel.equalsIgnoreCase(CHANNEL)) return;

        String message = new String(messageBytes, StandardCharsets.UTF_8);
        String[] parts = message.split(":", 2);

        if (parts.length != 2) {
            return;
        }

        String action = parts[0].toUpperCase();
        UUID uuid;

        try {
            uuid = UUID.fromString(parts[1]);
        } catch (IllegalArgumentException e) {
            return;
        }

        switch (action) {
            case "FREEZE" -> frozenPlayers.put(uuid, true);
            case "UNFREEZE" -> frozenPlayers.remove(uuid);
        }
    }
}