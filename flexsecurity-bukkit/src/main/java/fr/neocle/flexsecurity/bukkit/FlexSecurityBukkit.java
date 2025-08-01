package fr.neocle.flexsecurity.bukkit;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

import fr.neocle.flexsecurity.bukkit.commands.*;
import fr.neocle.flexsecurity.bukkit.listeners.DiscordSRVBridgeListener;
import fr.neocle.flexsecurity.configs.WebhooksManager;
import net.dv8tion.jda.internal.utils.JDALogger;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import fr.neocle.flexsecurity.bukkit.listeners.FreezeListener;
import fr.neocle.flexsecurity.bukkit.listeners.PlayerListener;
import fr.neocle.flexsecurity.bukkit.platform.BukkitAdapter;
import fr.neocle.flexsecurity.common.platform.PlatformAdapter;
import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.discord.VerificationBot;
import fr.neocle.flexsecurity.utils.DependencyDownloader;
import fr.neocle.flexsecurity.utils.DynamicClassLoader;

public class FlexSecurityBukkit extends JavaPlugin {
    public static final String FREEZE_CHANNEL = "flexsecurity:freeze";
    public static final String DISCORDSRV_CHANNEL = "flexsecurity:discordsrv";

    private final ConcurrentHashMap<UUID, Boolean> frozenPlayers = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private Path dataDirectory;
    private DatabaseManager databaseManager;
    private VerificationBot discordBot;
    private PlatformAdapter platformAdapter;
    private boolean proxyMode;
    private boolean standaloneMode;

    @Override
    public void onEnable() {
        JDALogger.setFallbackLoggerEnabled(false);
        this.dataDirectory = getDataFolder().toPath();

        try {
            if (Files.notExists(dataDirectory)) {
                Files.createDirectories(dataDirectory);
            }

            ConfigManager.initialize(getLogger(), dataDirectory);

            initializeLanguage();
            detectProxyMode();

            getLogger().info(LanguageManager.getMessageString("system.data-directory-created",
                    Map.of("path", dataDirectory.toAbsolutePath().toString())));

            if (proxyMode) {
                getLogger().info(LanguageManager.getMessageString("system.bukkit.proxy-mode"));
                initializeProxyMode();
            } else {
                getLogger().info(LanguageManager.getMessageString("system.bukkit.standalone-mode"));
                initializeStandaloneMode();
            }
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
        if (proxyMode) {
            getServer().getMessenger().unregisterIncomingPluginChannel(this);
            getServer().getMessenger().unregisterOutgoingPluginChannel(this);
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        if (discordBot != null) {
            discordBot.shutdown();
        }
        if (standaloneMode) {
            DynamicClassLoader.unloadH2Driver();
        }
        getLogger().info(LanguageManager.getMessageString("system.shutdown-success"));
    }

    private void detectProxyMode() {
        boolean bungeeCordEnabled = false;
        boolean velocityEnabled = false;
        File serverRoot = Bukkit.getServer().getWorldContainer();

        try {
            File spigotYml = new File(serverRoot, "spigot.yml");
            if (spigotYml.exists()) {
                YamlConfiguration spigotConfig = YamlConfiguration.loadConfiguration(spigotYml);
                bungeeCordEnabled = spigotConfig.getBoolean("settings.bungeecord", false);
                getLogger().info(LanguageManager.getMessageString("system.bukkit.spigot-config-loaded",
                        Map.of("bungeecord", String.valueOf(bungeeCordEnabled))));
            }

            File paperConfigFile = Optional.of(new File(serverRoot, "config/paper-global.yml"))
                    .filter(File::exists)
                    .orElseGet(() -> {
                        File legacy = new File(serverRoot, "paper-global.yml");
                        return legacy.exists() ? legacy : null;
                    });

            if (paperConfigFile != null) {
                YamlConfiguration paperConfig = YamlConfiguration.loadConfiguration(paperConfigFile);
                velocityEnabled = paperConfig.getBoolean("proxies.velocity.enabled", false)
                        || paperConfig.getBoolean("settings.velocity-support.enabled", false);
                getLogger().info(LanguageManager.getMessageString("system.bukkit.paper-config-loaded",
                        Map.of("filename", paperConfigFile.getName(), "velocity", String.valueOf(velocityEnabled))));
            }

        } catch (Exception e) {
            getLogger().warning(LanguageManager.getMessageString("system.bukkit.proxy-detection-failed",
                    Map.of("message", e.getMessage())));
            e.printStackTrace();
        }

        this.proxyMode = bungeeCordEnabled || velocityEnabled;
        this.standaloneMode = !this.proxyMode;
        getLogger().info(LanguageManager.getMessageString("system.bukkit.proxy-detection-complete",
                Map.of("bungeecord", String.valueOf(bungeeCordEnabled),
                        "velocity", String.valueOf(velocityEnabled),
                        "proxy_mode", String.valueOf(proxyMode))));
    }

    private void initializeProxyMode() {
        DiscordSRVBridgeListener discordSRVBridgeListener = new DiscordSRVBridgeListener();
        FreezeListener freezeListener = new FreezeListener(frozenPlayers, this);

        Bukkit.getMessenger().registerIncomingPluginChannel(this, DISCORDSRV_CHANNEL, discordSRVBridgeListener);
        Bukkit.getMessenger().registerIncomingPluginChannel(this, FREEZE_CHANNEL, freezeListener);

        Bukkit.getPluginManager().registerEvents(freezeListener, this);
        getLogger().info(LanguageManager.getMessageString("system.bukkit.proxy-mode-initialized"));
    }

    private void initializeStandaloneMode() {
        DependencyDownloader downloader = new DependencyDownloader(dataDirectory);
        downloader.downloadH2IfNeeded()
                .thenCompose(success -> {
                    if (!success) return CompletableFuture.completedFuture(false);
                    if (!DynamicClassLoader.loadH2Driver(downloader.getH2JarPath())) return CompletableFuture.completedFuture(false);
                    return CompletableFuture.supplyAsync(() -> {
                        try {
                            ConfigManager.initialize(getLogger(), dataDirectory);
                            WebhooksManager.initialize(getLogger(), dataDirectory);
                            databaseManager = new DatabaseManager(dataDirectory.resolve("database").toAbsolutePath().toString());
                            discordBot = new VerificationBot(getLogger(), databaseManager, dataDirectory);
                            platformAdapter = new BukkitAdapter(this, standaloneMode, frozenPlayers);
                            return true;
                        } catch (Exception e) {
                            getLogger().severe(LanguageManager.getMessageString("system.bukkit.components-initialization-failed",
                                    Map.of("message", e.getMessage())));
                            e.printStackTrace();
                            return false;
                        }
                    });
                })
                .thenAccept(success -> Bukkit.getScheduler().runTask(this, () -> {
                    if (success) {
                        registerStandaloneCommands();

                        Bukkit.getPluginManager().registerEvents(new FreezeListener(frozenPlayers, this), this);
                        Bukkit.getPluginManager().registerEvents(new PlayerListener(databaseManager, discordBot, platformAdapter, this), this);

                        scheduleCleanupTasks();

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
                        getLogger().severe(LanguageManager.getMessageString("system.bukkit.standalone-initialization-failed"));
                    }
                }))
                .exceptionally(throwable -> {
                    getLogger().severe(LanguageManager.getMessageString("system.initialization-exception",
                            Map.of("message", throwable.getMessage())));
                    throwable.printStackTrace();
                    return null;
                });
    }

    private void registerStandaloneCommands() {
        Objects.requireNonNull(getCommand("verify")).setExecutor(new Verify(databaseManager, platformAdapter, discordBot));
        Objects.requireNonNull(getCommand("forceverify")).setExecutor(new ForceVerify(databaseManager, platformAdapter, discordBot));
        Objects.requireNonNull(getCommand("unverify")).setExecutor(new Unverify(databaseManager, platformAdapter, discordBot));

        boolean twoFaEnabled = ConfigManager.getBoolean("2fa.enabled");
        if (twoFaEnabled) {
            Objects.requireNonNull(getCommand("2fa")).setExecutor(new TwoFa(databaseManager, frozenPlayers, platformAdapter, discordBot));
        }
    }

    private void initializeLanguage() {
        String lang = ConfigManager.getString("language");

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
            if (databaseManager == null) return;
            databaseManager.getVerificationCodesDao().deleteExpiredCodes();
            for (String uuidStr : databaseManager.getTwoFaCodesDao().getExpired2faPlayers()) {
                Player player = Bukkit.getPlayer(UUID.fromString(uuidStr));
                if (player != null) {
                    Bukkit.getScheduler().runTask(this, () ->
                            player.kick(LanguageManager.getMessageComponent("commands.two-fa.kick-message")));
                }
            }
            databaseManager.getTwoFaCodesDao().deleteExpired2faCodes();
            databaseManager.getTwoFaSessionsDao().removeExpired2faSessions();
        }, 0, 1, TimeUnit.MINUTES);
    }

    public boolean isProxyMode() { return proxyMode; }
    public boolean isStandaloneMode() { return standaloneMode; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public VerificationBot getDiscordBot() { return discordBot; }
}