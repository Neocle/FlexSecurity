package fr.neocle.flexsecurity.discord.managers;

import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;

import fr.neocle.flexsecurity.configs.LanguageManager;
import fr.neocle.flexsecurity.database.DatabaseManager;

public class RoleManager {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private final DatabaseManager databaseManager;

    public RoleManager(Logger logger, DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void assignRoleToUser(String code, JDA jda, long guildId, long roleId) {
        if (jda == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.jda-not-initialized"));
            return;
        }

        String discordUserId = databaseManager.getVerificationCodesDao().getDiscordUserIdByCode(code);
        if (discordUserId == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.no-discord-user-for-code",
                    Map.of("code", code)));
            return;
        }

        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.guild-not-found",
                    Map.of("guild_id", String.valueOf(guildId))));
            return;
        }

        Role role = guild.getRoleById(roleId);
        if (role == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.role-not-found",
                    Map.of("role_id", String.valueOf(roleId))));
            return;
        }

        guild.retrieveMemberById(discordUserId).queue(
                member -> guild.addRoleToMember(member, role).queue(
                        success -> {},
                        failure -> logger.log(Level.SEVERE, LanguageManager.getMessageString("system.discord.role-manager.role-assign-failed",
                                Map.of("user_id", discordUserId)), failure)
                ),
                error -> logger.log(Level.WARNING, LanguageManager.getMessageString("system.discord.role-manager.member-retrieve-failed",
                        Map.of("user_id", discordUserId)), error)
        );
    }

    public void removeRoleFromUser(String discordUserId, JDA jda, long guildId, long roleId) {
        if (jda == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.jda-not-initialized"));
            return;
        }

        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.guild-not-found",
                    Map.of("guild_id", String.valueOf(guildId))));
            return;
        }

        Role role = guild.getRoleById(roleId);
        if (role == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.role-not-found",
                    Map.of("role_id", String.valueOf(roleId))));
            return;
        }

        guild.retrieveMemberById(discordUserId).queue(
                member -> guild.removeRoleFromMember(member, role).queue(
                        success -> {},
                        failure -> logger.log(Level.SEVERE, LanguageManager.getMessageString("system.discord.role-manager.role-remove-failed",
                                Map.of("user_id", discordUserId)), failure)
                ),
                error -> logger.log(Level.WARNING, LanguageManager.getMessageString("system.discord.role-manager.member-retrieve-failed",
                        Map.of("user_id", discordUserId)), error)
        );
    }


    public boolean hasRole(String discordUserId, JDA jda, long guildId, long twofaRoleId) {
        Guild guild = jda.getGuildById(guildId);
        if (guild == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.guild-not-found-for-id",
                    Map.of("guild_id", String.valueOf(guildId))));
            return false;
        }

        Member member = guild.retrieveMemberById(discordUserId).complete();
        if (member == null) {
            logger.warning(LanguageManager.getMessageString("system.discord.role-manager.member-not-found-for-id",
                    Map.of("user_id", discordUserId)));
            return false;
        }

        return member.getRoles().stream().anyMatch(role -> role.getIdLong() == twofaRoleId);
    }
}