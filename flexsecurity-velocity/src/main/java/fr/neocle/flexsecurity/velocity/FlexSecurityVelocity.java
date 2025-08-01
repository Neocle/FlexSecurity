package fr.neocle.flexsecurity.velocity;

import javax.inject.Inject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;

import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.configs.WebhooksManager;
import fr.neocle.flexsecurity.utils.DependencyDownloader;
import fr.neocle.flexsecurity.utils.DynamicClassLoader;
import fr.neocle.flexsecurity.velocity.platform.VelocityAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import fr.neocle.flexsecurity.velocity.commands.*;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;

import fr.neocle.flexsecurity.velocity.listeners.PlayerListener;

public class FlexSecurityVelocity {

    private static final Logger LOGGER = Logger.getLogger("FlexSecurity");
    private static final MinecraftChannelIdentifier CHANNEL = MinecraftChannelIdentifier.create("flexsecurity", "command");

    public static final MinecraftChannelIdentifier DISCORDSRV_CHANNEL =
            MinecraftChannelIdentifier.create("flexsecurity", "discordsrv");

    public static final MinecraftChannelIdentifier FREEZE_CHANNEL =
            MinecraftChannelIdentifier.create("flexsecurity", "freeze");

    private final ProxyServer server;
    private final Path dataDirectory;
    private final ConcurrentHashMap<UUID, Boolean> frozenPlayers = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private DatabaseManager databaseManager;
    private VerificationBot discordBot;
    private PlatformAdapter platformAdapter;

    @Inject
    public FlexSecurityVelocity(ProxyServer server, Logger injectedLogger, @DataDirectory Path dataDirectory) {
        this.server = server;
        this.dataDirectory = Paths.get("plugins", "FlexSecurity");
    }

    private void registerCommands() {
        var commandManager = server.getCommandManager();

        commandManager.register(commandManager.metaBuilder("verify").build(), new Verify(databaseManager, platformAdapter, discordBot));
        commandManager.register(commandManager.metaBuilder("forceverify").build(), new ForceVerify(databaseManager, platformAdapter, discordBot));
        commandManager.register(commandManager.metaBuilder("unverify").build(), new Unverify(databaseManager, platformAdapter, discordBot));

        boolean twoFaEnabled = ConfigManager.getBoolean("2fa.enabled");
        if (twoFaEnabled) {
            commandManager.register(commandManager.metaBuilder("2fa").build(), new TwoFa(databaseManager, frozenPlayers, platformAdapter, discordBot));
        }
    }
    private void registerChannels() {
        server.getChannelRegistrar().register(CHANNEL);
        server.getChannelRegistrar().register(DISCORDSRV_CHANNEL);
        server.getChannelRegistrar().register(FREEZE_CHANNEL);
    }

    public void initializeLanguage() {
        String lang = (String) ConfigManager.getConfigValue("language");

        if ("locale".equalsIgnoreCase(lang)) {
            Locale defaultLocale = Locale.getDefault();
            lang = defaultLocale.getLanguage() + "_" + defaultLocale.getCountry();
        }

        LOGGER.info(LanguageManager.getMessageString("system.language.loading",
                Map.of("lang", lang)));
        LanguageManager.initialize(LOGGER, dataDirectory);
        LanguageManager.loadLanguage(lang);
    }

    private void scheduleCleanupTasks() {
        scheduler.scheduleAtFixedRate(() -> {
            databaseManager.getVerificationCodesDao().deleteExpiredCodes();

            var expiredUuids = databaseManager.getTwoFaCodesDao().getExpired2faPlayers();
            for (String uuidStr : expiredUuids) {
                server.getPlayer(UUID.fromString(uuidStr)).ifPresent(player -> player.disconnect(
                        LanguageManager.getMessageComponent("commands.two-fa.kick-message")));
            }

            databaseManager.getTwoFaCodesDao().deleteExpired2faCodes();
            databaseManager.getTwoFaSessionsDao().removeExpired2faSessions();
        }, 0, 1, TimeUnit.MINUTES);
    }


    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        try {
            if (!Files.exists(dataDirectory)) {
                Files.createDirectories(dataDirectory);
                LOGGER.info(LanguageManager.getMessageString("system.data-directory-created",
                        Map.of("path", dataDirectory.toAbsolutePath().toString())));
            }

            LOGGER.info(LanguageManager.getMessageString("system.initialization-starting"));

            DependencyDownloader downloader = new DependencyDownloader(dataDirectory);
            CompletableFuture<Boolean> downloadFuture = downloader.downloadH2IfNeeded();

            downloadFuture.thenCompose(success -> {
                if (!success) {
                    LOGGER.severe(LanguageManager.getMessageString("system.database.h2-download-failed"));
                    return CompletableFuture.completedFuture(false);
                }

                if (!DynamicClassLoader.loadH2Driver(downloader.getH2JarPath())) {
                    LOGGER.severe(LanguageManager.getMessageString("system.database.h2-driver-load-failed"));
                    return CompletableFuture.completedFuture(false);
                }

                return CompletableFuture.supplyAsync(() -> {
                    try {
                        ConfigManager.initialize(LOGGER, dataDirectory);
                        WebhooksManager.initialize(LOGGER, dataDirectory);
                        initializeLanguage();

                        databaseManager = new DatabaseManager(dataDirectory.resolve("database").toAbsolutePath().toString());
                        discordBot = new VerificationBot(LOGGER, databaseManager, dataDirectory);
                        platformAdapter = new VelocityAdapter(server, this);

                        PlayerListener playerListener = new PlayerListener(
                                databaseManager,
                                discordBot,
                                platformAdapter,
                                this,
                                server
                        );
                        server.getEventManager().register(this, playerListener);

                        registerCommands();
                        registerChannels();
                        scheduleCleanupTasks();

                        return true;
                    } catch (Exception e) {
                        LOGGER.severe(LanguageManager.getMessageString("system.initialization-exception",
                                Map.of("message", e.getMessage())));
                        e.printStackTrace();
                        return false;
                    }
                });
            }).thenAccept(success -> {
                if (success) {
                    final String green = "\u001B[32m";
                    final String reset = "\u001B[0m";
                    LOGGER.info(green + "   ___ _            __                      _ _         " + reset);
                    LOGGER.info(green + "  / __\\ | _____  __/ _\\ ___  ___ _   _ _ __(_) |_ _   _ " + reset);
                    LOGGER.info(green + " / _\\ | |/ _ \\ \\/ /\\ \\ / _ \\/ __| | | | '__| | __| | | |" + reset);
                    LOGGER.info(green + "/ /   | |  __/>  < _\\ \\  __/ (__| |_| | |  | | |_| |_| |" + reset);
                    LOGGER.info(green + "\\/    |_|\\___/_/\\_\\\\__/\\___|\\___|\\__,_|_|  |_|\\__|\\__, |" + reset);
                    LOGGER.info(green + "                                                  |___/ " + reset);
                    LOGGER.info(green + LanguageManager.getMessageString("system.initialization-success") + reset);
                } else {
                    LOGGER.severe(LanguageManager.getMessageString("system.initialization-failed"));
                }
            }).exceptionally(throwable -> {
                LOGGER.severe(LanguageManager.getMessageString("system.initialization-exception",
                        Map.of("message", throwable.getMessage())));
                throwable.printStackTrace();
                return null;
            });

        } catch (IOException e) {
            LOGGER.severe(LanguageManager.getMessageString("system.bukkit.data-directory-creation-failed",
                    Map.of("message", e.getMessage())));
            e.printStackTrace();
        }
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        LOGGER.info(LanguageManager.getMessageString("system.shutdown-starting"));

        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        if (databaseManager != null) {
            databaseManager.close();
        }

        if (discordBot != null) {
            discordBot.shutdown();
        }

        DynamicClassLoader.unloadH2Driver();

        LOGGER.info(LanguageManager.getMessageString("system.shutdown-success"));
    }

    public void sendCommandToBackend(String command, String serverName) {
        byte[] message = command.getBytes(StandardCharsets.UTF_8);

        if (serverName == null || serverName.isEmpty()) {
            server.getAllServers().forEach(registeredServer -> {
                registeredServer.sendPluginMessage(CHANNEL, message);
            });
        } else {
            server.getAllServers().stream()
                    .filter(s -> s.getServerInfo().getName().equalsIgnoreCase(serverName))
                    .findFirst()
                    .ifPresent(registeredServer -> {
                        registeredServer.sendPluginMessage(CHANNEL, message);
                    });
        }
    }


    public static Logger getLogger() {
        return LOGGER;
    }

    public ConcurrentHashMap<UUID, Boolean> getFrozenPlayers() {
        return frozenPlayers;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public VerificationBot getDiscordBot() {
        return discordBot;
    }
}