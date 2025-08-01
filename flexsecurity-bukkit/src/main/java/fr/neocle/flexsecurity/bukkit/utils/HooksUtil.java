package fr.neocle.flexsecurity.bukkit.utils;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public class HooksUtil {
    public static boolean isDiscordSrvLoaded() {
        Plugin plugin = Bukkit.getPluginManager().getPlugin("DiscordSRV");
        return plugin != null && plugin.isEnabled();
    }
}
