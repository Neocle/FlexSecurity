package fr.neocle.flexsecurity.discord.handlers;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.neocle.flexsecurity.configs.ConfigManager;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class AttachmentHandler {
    private static final Logger logger = Logger.getLogger("FlexSecurity");
    private final Path configDirectory;

    public AttachmentHandler(Path configDirectory) {
        this.configDirectory = configDirectory;
    }

    public File getAttachmentFile() {
        String attachmentPath = (String) ConfigManager.getConfigValue("verification.attachment");

        if (attachmentPath == null || attachmentPath.trim().isEmpty()) {
            return null;
        }

        if (attachmentPath.startsWith("http://") || attachmentPath.startsWith("https://")) {
            return null;
        }

        try {
            Path attachmentFilePath = configDirectory.resolve(attachmentPath);

            if (!Files.exists(attachmentFilePath)) {
                logger.warning(LanguageManager.getMessageString("system.discord.attachment.file-not-found",
                        Map.of("path", attachmentFilePath.toString())));
                return null;
            }

            return attachmentFilePath.toFile();
        } catch (Exception e) {
            logger.log(Level.WARNING, LanguageManager.getMessageString("system.discord.attachment.file-path-resolve-failed",
                    Map.of("path", attachmentPath)), e);
            return null;
        }
    }

    public boolean isAttachmentUrl() {
        String attachmentPath = (String) ConfigManager.getConfigValue("verification.attachment");
        return attachmentPath != null && (attachmentPath.startsWith("http://") || attachmentPath.startsWith("https://"));
    }

    public String getAttachmentUrl() {
        if (isAttachmentUrl()) {
            return (String) ConfigManager.getConfigValue("verification.attachment");
        }
        return null;
    }
}