package fr.neocle.flexsecurity.utils;

import java.util.*;
import fr.neocle.flexsecurity.configs.ConfigManager;

@SuppressWarnings("unchecked")
public class EmbedUtil {

    public static WebhookUtil.EmbedObject parseEmbed(Map<String, Object> embedConfig, Map<String, String> placeholders) {
        Map<String, Object> config = ConfigManager.replacePlaceholdersInMap(embedConfig, placeholders);

        String title = (String) config.get("title");
        String description = (String) config.get("description");
        String url = (String) config.get("url");
        String color = (String) config.get("color");
        Map<String, Object> footerMap = (Map<String, Object>) config.get("footer");
        Map<String, Object> authorMap = (Map<String, Object>) config.get("author");
        String thumbnail = (String) config.get("thumbnail");
        String image = (String) config.get("image");
        boolean timestamp = Boolean.parseBoolean(String.valueOf(config.getOrDefault("timestamp", false)));

        WebhookUtil.EmbedObject embed = new WebhookUtil.EmbedObject();

        if (title != null && !title.isBlank()) embed.setTitle(title);
        if (description != null && !description.isBlank()) embed.setDescription(description);
        if (url != null && !url.isBlank()) embed.setUrl(url);
        if (color != null && !color.isBlank()) embed.setColor(color);
        if (footerMap != null && footerMap.get("text") != null) {
            embed.setFooter((String) footerMap.get("text"), (String) footerMap.get("icon_url"));
        }
        if (authorMap != null && authorMap.get("name") != null) {
            embed.setAuthor((String) authorMap.get("name"), (String) authorMap.get("url"), (String) authorMap.get("icon_url"));
        }
        if (thumbnail != null && !thumbnail.isBlank()) embed.setThumbnail(thumbnail);
        if (image != null && !image.isBlank()) embed.setImage(image);
        if (timestamp) embed.setTimestampNow();

        Object fieldsObj = config.get("fields");
        if (fieldsObj instanceof List<?> fieldList) {
            for (Object fieldItem : fieldList) {
                if (fieldItem instanceof Map<?, ?> rawMap) {
                    Map<String, Object> fieldMap = new HashMap<>();
                    for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                        fieldMap.put(String.valueOf(entry.getKey()), entry.getValue());
                    }

                    String fieldName = (String) fieldMap.get("name");
                    String fieldValue = (String) fieldMap.get("value");

                    Object inlineObj = fieldMap.getOrDefault("inline", false);
                    boolean inline;

                    if (inlineObj instanceof Boolean b) {
                        inline = b;
                    } else if (inlineObj instanceof String s) {
                        inline = Boolean.parseBoolean(s);
                    } else {
                        inline = false;
                    }

                    embed.addField(fieldName, fieldValue, inline);
                }
            }
        }

        return embed;
    }
}
