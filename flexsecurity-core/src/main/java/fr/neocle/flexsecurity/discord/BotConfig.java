package fr.neocle.flexsecurity.discord;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.WebhooksManager;

public class BotConfig {
    private final String botToken;
    private final long guildId;
    private final long roleId;
    private final long adminRoleId;
    private final long twofaRoleId;
    private final String verifyWebhookURL;
    private final String unverifyWebhookURL;
    private final String forceverifyWebhookURL;
    private final String twoFAWebhookURL;
    private final String panelCommand;
    private final String whoIsCommand;
    private final String unVerifyCommand;
    private final boolean whoIsCommandEnabled;
    private final boolean unVerifyCommandEnabled;

    public BotConfig() {
        this.botToken = ConfigManager.getString("discord-bot.token");
        this.guildId = Long.parseLong((String) ConfigManager.getConfigValue("discord-bot.guild-id"));
        this.roleId = Long.parseLong((String) ConfigManager.getConfigValue("discord-bot.verified-role-id"));
        this.adminRoleId = Long.parseLong((String) ConfigManager.getConfigValue("discord-bot.admin-role-id"));
        this.twofaRoleId = Long.parseLong((String) ConfigManager.getConfigValue("discord-bot.2fa-required-role-id"));

        this.verifyWebhookURL = WebhooksManager.getString("verify.url");
        this.unverifyWebhookURL = WebhooksManager.getString("unverify.url");
        this.forceverifyWebhookURL = WebhooksManager.getString("force-verify.url");
        this.twoFAWebhookURL = WebhooksManager.getString("two-fa.url");

        String panelCommandTitle = ConfigManager.getString("verification.panel-command");
        String whoIsCommandTitle = ConfigManager.getString("slash-commands.who-is.command");
        String unVerifyCommandTitle = ConfigManager.getString("slash-commands.unverify.command");
        this.panelCommand = (panelCommandTitle != null && !panelCommandTitle.trim().isEmpty()) ? panelCommandTitle : "panel";
        this.whoIsCommand = (whoIsCommandTitle != null && !whoIsCommandTitle.trim().isEmpty()) ? whoIsCommandTitle : "whois";
        this.unVerifyCommand = (unVerifyCommandTitle != null && !unVerifyCommandTitle.trim().isEmpty()) ? unVerifyCommandTitle : "whois";

        this.whoIsCommandEnabled = ConfigManager.getConfigBool("slash-commands.who-is.enabled");
        this.unVerifyCommandEnabled = ConfigManager.getConfigBool("slash-commands.unverify.enabled");

    }

    public String getBotToken() { return botToken; }
    public long getGuildId() { return guildId; }
    public long getRoleId() { return roleId; }
    public long getAdminRoleId() { return adminRoleId; }
    public long getTwofaRoleId() { return twofaRoleId; }
    public String getVerifyWebhookURL() { return verifyWebhookURL; }
    public String getUnverifyWebhookURL() { return unverifyWebhookURL; }
    public String getForceverifyWebhookURL() { return forceverifyWebhookURL; }
    public String getTwoFAWebhookURL() { return twoFAWebhookURL; }
    public String getPanelCommand() { return panelCommand; }
    public String getWhoIsCommand() { return whoIsCommand; }
    public String getUnVerifyCommand() { return unVerifyCommand; }
    public boolean isWhoIsCommandEnabled() { return whoIsCommandEnabled; }
    public boolean isUnVerifyCommandEnabled() { return unVerifyCommandEnabled; }
}