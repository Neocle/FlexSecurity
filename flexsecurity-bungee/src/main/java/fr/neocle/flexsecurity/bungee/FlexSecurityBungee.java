package fr.neocle.flexsecurity.bungee;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import fr.neocle.flexsecurity.configs.WebhooksManager;
import net.dv8tion.jda.internal.utils.JDALogger;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;

import fr.neocle.flexsecurity.bungee.commands.ForceVerify;
import fr.neocle.flexsecurity.bungee.commands.TwoFa;
import fr.neocle.flexsecurity.bungee.commands.Unverify;
import fr.neocle.flexsecurity.bungee.commands.Verify;
import fr.neocle.flexsecurity.bungee.listeners.PlayerListener;
import fr.neocle.flexsecurity.bungee.platform.BungeeAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.utils.DependencyDownloader;
import fr.neocle.flexsecurity.utils.DynamicClassLoader;

public class FlexSecurityBungee extends Plugin {

    private static final String CHANNEL = "flexsecurity:command";
    private final ConcurrentHashMap<UUID, Boolean> frozenPlayers = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private Path dataDirectory;
    private DatabaseManager databaseManager;
    private VerificationBot discordBot;
    private PlatformAdapter platformAdapter;

    @Override
    public void onEnable() {
        JDALogger.setFallbackLoggerEnabled(false);
        try {
            this.dataDirectory = Paths.get("plugins", "FlexSecurity");

            if (!Files.exists(dataDirectory)) {
                Files.createDirectories(dataDirectory);
                getLogger().info(LanguageManager.getMessageString("system.data-directory-created",
                        Map.of("path", dataDirectory.toAbsolutePath().toString())));
            }

            getLogger().info(LanguageManager.getMessageString("system.initialization-starting"));

            DependencyDownloader downloader = new DependencyDownloader(dataDirectory);
            CompletableFuture<Boolean> downloadFuture = downloader.downloadH2IfNeeded();

            downloadFuture.thenCompose(success -> {
                if (!success) {
                    getLogger().severe(LanguageManager.getMessageString("system.database.h2-download-failed"));
                    return CompletableFuture.completedFuture(false);
                }

                if (!DynamicClassLoader.loadH2Driver(downloader.getH2JarPath())) {
                    getLogger().severe(LanguageManager.getMessageString("system.database.h2-driver-load-failed"));
                    return CompletableFuture.completedFuture(false);
                }

                return CompletableFuture.supplyAsync(() -> {
                    try {
                        ConfigManager.initialize(getLogger(), dataDirectory);
                        WebhooksManager.initialize(getLogger(), dataDirectory);
                        initializeLanguage();

                        databaseManager = new DatabaseManager(dataDirectory.resolve("database").toAbsolutePath().toString());
                        discordBot = new VerificationBot(getLogger(), databaseManager, dataDirectory);
                        platformAdapter = new BungeeAdapter(getProxy(), this);

                        PlayerListener playerListener = new PlayerListener(
                                databaseManager,
                                discordBot,
                                platformAdapter,
                                this,
                                getProxy()
                        );
                        getProxy().getPluginManager().registerListener(this, playerListener);

                        registerCommands();
                        registerChannels();
                        scheduleCleanupTasks();

                        return true;
                    } catch (Exception e) {
                        getLogger().severe(LanguageManager.getMessageString("system.initialization-exception",
                                Map.of("message", e.getMessage())));
                        e.printStackTrace();
                        return false;
                    }
                });
            }).thenAccept(success -> {
                if (success) {
                    final String green = "\u001B[32m";
                    final String reset = "\u001B[0m";
                    getLogger().info(green + "   ___ _            __                      _ _         " + reset);
                    getLogger().info(green + "  / __\\ | _____  __/ _\\ ___  ___ _   _ _ __(_) |_ _   _ " + reset);
                    getLogger().info(green + " / _\\ | |/ _ \\ \\/ /\\ \\ / _ \\/ __| | | | '__| | __| | | |" + reset);
                    getLogger().info(green + "/ /   | |  __/>  < _\\ \\  __/ (__| |_| | |  | | |_| |_| |" + reset);
                    getLogger().info(green + "\\/    |_|\\___/_/\\_\\\\__/\\___|\\___|\\__,_|_|  |_|\\__|\\__, |" + reset);
                    getLogger().info(green + "                                                  |___/ " + reset);
                    getLogger().info(green + LanguageManager.getMessageString("system.initialization-success") + reset);
                } else {
                    getLogger().severe(LanguageManager.getMessageString("system.initialization-failed"));
                }
            }).exceptionally(throwable -> {
                getLogger().severe(LanguageManager.getMessageString("system.initialization-exception",
                        Map.of("message", throwable.getMessage())));
                throwable.printStackTrace();
                return null;
            });

        } catch (IOException e) {
            getLogger().severe(LanguageManager.getMessageString("system.bukkit.data-directory-creation-failed",
                    Map.of("message", e.getMessage())));
            e.printStackTrace();
        }
    }

    @Override
    public void onDisable() {
        getLogger().info(LanguageManager.getMessageString("system.shutdown-starting"));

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

        getLogger().info(LanguageManager.getMessageString("system.shutdown-success"));
    }

    private void registerCommands() {
        getProxy().getPluginManager().registerCommand(this, new Verify(databaseManager, platformAdapter, discordBot));
        getProxy().getPluginManager().registerCommand(this, new ForceVerify(databaseManager, platformAdapter, discordBot));
        getProxy().getPluginManager().registerCommand(this, new Unverify(databaseManager, platformAdapter, discordBot));

        boolean twoFaEnabled = ConfigManager.getBoolean("2fa.enabled");
        if (twoFaEnabled) {
            getProxy().getPluginManager().registerCommand(this, new TwoFa(databaseManager, frozenPlayers, platformAdapter, discordBot));
        }
    }

    private void registerChannels() {
        getProxy().registerChannel(CHANNEL);
    }

    public void initializeLanguage() {
        String lang = (String) ConfigManager.getConfigValue("language");

        if ("locale".equalsIgnoreCase(lang)) {
            Locale defaultLocale = Locale.getDefault();
            lang = defaultLocale.getLanguage() + "_" + defaultLocale.getCountry();
        }

        getLogger().info(LanguageManager.getMessageString("system.language.loading",
                Map.of("lang", lang)));
        LanguageManager.initialize(getLogger(), dataDirectory);
        LanguageManager.loadLanguage(lang);
    }

    private void scheduleCleanupTasks() {
        scheduler.scheduleAtFixedRate(() -> {
            databaseManager.getVerificationCodesDao().deleteExpiredCodes();

            var expiredUuids = databaseManager.getTwoFaCodesDao().getExpired2faPlayers();
            for (String uuidStr : expiredUuids) {
                ProxiedPlayer player = getProxy().getPlayer(UUID.fromString(uuidStr));
                if (player != null) {
                    player.disconnect(LanguageManager.getBungeeMessageComponent(player, "commands.two-fa.kick-message"));
                }
            }

            databaseManager.getTwoFaCodesDao().deleteExpired2faCodes();
            databaseManager.getTwoFaSessionsDao().removeExpired2faSessions();
        }, 0, 1, TimeUnit.MINUTES);
    }

    public void sendCommandToBackend(String command, String serverName) {
        byte[] message = command.getBytes(StandardCharsets.UTF_8);

        if (serverName == null || serverName.isEmpty()) {
            getProxy().getServers().values().forEach(serverInfo -> {
                serverInfo.sendData(CHANNEL, message);
            });
        } else {
            getProxy().getServers().values().stream()
                    .filter(s -> s.getName().equalsIgnoreCase(serverName))
                    .findFirst()
                    .ifPresent(serverInfo -> {
                        serverInfo.sendData(CHANNEL, message);
                    });
        }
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