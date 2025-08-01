package fr.neocle.flexsecurity.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class DurationUtil {
    private static final Pattern DURATION_PATTERN = Pattern.compile("(?i)^(\\d+)(s|m|h|d|w|mo|y)$");

    public static long parseDurationMillis(String input) {
        if (input == null || input.isEmpty()) return -1;

        Matcher matcher = DURATION_PATTERN.matcher(input);
        if (!matcher.matches()) return -1;

        long value;
        try {
            value = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException e) {
            return -1;
        }

        String unit = matcher.group(2).toLowerCase();

        switch (unit) {
            case "s":
                return value * 1000L;
            case "m":
                return value * 60L * 1000L;
            case "h":
                return value * 60L * 60L * 1000L;
            case "d":
                return value * 24L * 60L * 60L * 1000L;
            case "w":
                return value * 7L * 24L * 60L * 60L * 1000L;
            case "mo":
                return value * 30L * 24L * 60L * 60L * 1000L; // Approximate 30 days
            case "y":
                return value * 365L * 24L * 60L * 60L * 1000L; // Approximate 365 days
            default:
                return -1;
        }
    }

    public static String formatDuration(String input) {
        if (input == null || input.isEmpty()) return LanguageManager.getMessageString("system.duration.invalid");

        Matcher matcher = DURATION_PATTERN.matcher(input);
        if (!matcher.matches()) return LanguageManager.getMessageString("system.duration.invalid");

        long value;
        try {
            value = Long.parseLong(matcher.group(1));
        } catch (NumberFormatException e) {
            return LanguageManager.getMessageString("system.duration.invalid");
        }

        String unit = matcher.group(2).toLowerCase();
        String unitFull;

        switch (unit) {
            case "s":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.second")
                        : LanguageManager.getMessageString("system.duration.units.seconds");
                break;
            case "m":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.minute")
                        : LanguageManager.getMessageString("system.duration.units.minutes");
                break;
            case "h":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.hour")
                        : LanguageManager.getMessageString("system.duration.units.hours");
                break;
            case "d":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.day")
                        : LanguageManager.getMessageString("system.duration.units.days");
                break;
            case "w":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.week")
                        : LanguageManager.getMessageString("system.duration.units.weeks");
                break;
            case "mo":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.month")
                        : LanguageManager.getMessageString("system.duration.units.months");
                break;
            case "y":
                unitFull = value == 1 ? LanguageManager.getMessageString("system.duration.units.year")
                        : LanguageManager.getMessageString("system.duration.units.years");
                break;
            default:
                return LanguageManager.getMessageString("system.duration.invalid");
        }

        return value + " " + unitFull;
    }
}