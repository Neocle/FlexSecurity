package fr.neocle.flexsecurity.discord;

import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.discord.managers.CommandManager;
import fr.neocle.flexsecurity.discord.managers.ActivityManager;
import fr.neocle.flexsecurity.discord.managers.RoleManager;
import fr.neocle.flexsecurity.utils.DurationUtil;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.database.DatabaseManager;
import fr.neocle.flexsecurity.utils.CodeGenerator;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;

public class VerificationBot extends ListenerAdapter {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private final DatabaseManager databaseManager;
    private final BotConfig config;
    private final RoleManager roleManager;
    private CommandManager commandManager;
    private JDA jda;

    @SuppressWarnings("deprecation")
    public VerificationBot(Logger logger, DatabaseManager databaseManager, Path configDirectory) {
        this.databaseManager = databaseManager;
        this.config = new BotConfig();
        this.roleManager = new RoleManager(logger, databaseManager);

        try {
            JDABuilder builder = JDABuilder.createDefault(config.getBotToken());
            builder.addEventListeners(this);
            this.jda = builder.build();
            this.jda.awaitReady();

            this.commandManager = new CommandManager(jda, config, databaseManager, configDirectory);

            logger.info(LanguageManager.getMessageString("system.discord.bot-logged-in",
                    Map.of("tag", jda.getSelfUser().getAsTag())));
            ActivityManager.applyBotActivity(this.jda);

            registerSlashCommands();

            logger.info(LanguageManager.getMessageString("system.discord.jda-initialized"));
        } catch (Exception e) {
            logger.log(Level.SEVERE, LanguageManager.getMessageString("system.discord.jda-initialization-failed"), e);
        }
    }

    private void registerSlashCommands() {
        String panelCommand = config.getPanelCommand();
        String whoIsCommand = config.getWhoIsCommand();
        String unVerifyCommand = config.getUnVerifyCommand();

        CommandListUpdateAction commands = this.jda.updateCommands()
                .addCommands(Commands.slash(panelCommand, "Send an embed with a validation code"));

        if (config.isWhoIsCommandEnabled()) {
            commands.addCommands(
                    Commands.slash(whoIsCommand, "Get information about a Discord user")
                            .addOption(OptionType.USER, "user", "The user to inspect", true)
            );
        }

        if (config.isUnVerifyCommandEnabled()) {
            commands.addCommands(
                    Commands.slash(unVerifyCommand, "Unverify your account")
            );
        }

        commands.queue(
                success -> logger.info(LanguageManager.getMessageString("system.discord.slash-commands-registered")),
                error -> logger.log(Level.SEVERE, LanguageManager.getMessageString("system.discord.slash-commands-failed"), error)
        );
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        commandManager.handleCommand(event);
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        if (!event.getComponentId().equals("get_code")) {
            return;
        }

        String discordUserId = event.getUser().getId();
        String code = CodeGenerator.generateCode(6);

        String expiryTimeConfig = ConfigManager.getString("verification.codes-expiry-time");
        String formattedDuration = DurationUtil.formatDuration(expiryTimeConfig);

        databaseManager.getVerificationCodesDao().storeCode(code, discordUserId);

        String replyMessage = LanguageManager.getMessageString("system.discord.validation-code-message",
                Map.of("code", code, "duration", formattedDuration));

        event.reply(replyMessage)
                .setEphemeral(true)
                .queue();
    }

    public void assignVerificationRole(String code) {
        roleManager.assignRoleToUser(code, jda, config.getGuildId(), config.getRoleId());
    }

    public void removeVerificationRole(String userId) {
        roleManager.removeRoleFromUser(userId, jda, config.getGuildId(), config.getRoleId());
    }

    public void send2FaCode(String discordUserId, String code) {
        String playerUuid = databaseManager.getVerificationCodesDao().getPlayerUuidFromDiscordUserId(discordUserId);

        if (playerUuid != null && databaseManager.getTwoFaSessionsDao().is2faSessionValid(playerUuid)) {
            return;
        }

        String expiryTimeConfig = ConfigManager.getString("2fa.codes-expiry-time");
        String formattedDuration = DurationUtil.formatDuration(expiryTimeConfig);

        User user = jda.retrieveUserById(discordUserId).complete();

        if (user == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.discord-user-not-found"));
            return;
        }

        String message = LanguageManager.getMessageString("system.discord.twofa-code-message",
                Map.of("code", code, "duration", formattedDuration));

        user.openPrivateChannel().queue(channel ->
                channel.sendMessage(message).queue()
        );
    }

    public boolean hasRole(String discordUserId, long requiredRoleId) {
        return roleManager.hasRole(discordUserId, jda, config.getGuildId(), config.getTwofaRoleId());
    }

    public String getVerifyWebhookURL() {
        return config.getVerifyWebhookURL();
    }

    public String getUnverifyWebhookURL() {
        return config.getUnverifyWebhookURL();
    }

    public String getForceVerifyWebhookURL() {
        return config.getForceverifyWebhookURL();
    }

    public String get2FAWebhookUrl() {
        return config.getTwoFAWebhookURL();
    }

    public long getRoleId() {
        return config.getTwofaRoleId();
    }

    public void shutdown() {
        if (jda != null) {
            logger.info(LanguageManager.getMessageString("system.discord.bot-shutting-down"));
            jda.shutdown();
            try {
                jda.awaitShutdown();
                logger.info(LanguageManager.getMessageString("system.discord.bot-shutdown-success"));
            } catch (InterruptedException e) {
                logger.warning(LanguageManager.getMessageString("system.discord.bot-shutdown-interrupted",
                        Map.of("message", e.getMessage())));
                Thread.currentThread().interrupt();
            }
        } else {
            logger.warning(LanguageManager.getMessageString("system.discord.jda-already-null"));
        }
    }
}