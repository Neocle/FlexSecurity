package fr.neocle.flexsecurity.discord.managers;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Activity;

import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public class ActivityManager {
    private static final Logger logger = Logger.getLogger("FlexSecurity");

    public static void applyBotActivity(JDA jda) {
        String type = ConfigManager.getString("discord-bot.activity.type").toLowerCase(Locale.ROOT);
        String text = ConfigManager.getString("discord-bot.activity.text");

        try {
            assert text != null;
            Activity activity;

            switch (type) {
                case "playing":
                    activity = Activity.playing(text);
                    break;
                case "listening":
                    activity = Activity.listening(text);
                    break;
                case "competing":
                    activity = Activity.competing(text);
                    break;
                case "watching":
                default:
                    activity = Activity.watching(text);
                    break;
            }

            jda.getPresence().setActivity(activity);
        } catch (Exception e) {
            logger.warning(LanguageManager.getMessageString("system.discord.activity.failed",
                    Map.of("message", e.getMessage())));
        }
    }
}
