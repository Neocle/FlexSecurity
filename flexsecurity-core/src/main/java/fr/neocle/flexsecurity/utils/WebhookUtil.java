package fr.neocle.flexsecurity.utils;

import javax.net.ssl.HttpsURLConnection;
import java.awt.Color;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import fr.neocle.flexsecurity.configs.LanguageManager;

public class WebhookUtil {

    private final String url;
    private String content;
    private String username;
    private String avatarUrl;
    private final List<EmbedObject> embeds = new ArrayList<>();

    public WebhookUtil(String url) {
        this.url = url;
    }

    public WebhookUtil setContent(String content) {
        this.content = content;
        return this;
    }

    public WebhookUtil setUsername(String username) {
        this.username = username;
        return this;
    }

    public WebhookUtil setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
        return this;
    }

    public WebhookUtil addEmbed(EmbedObject embed) {
        embeds.add(embed);
        return this;
    }

    public void execute() throws IOException {
        if (content == null && embeds.isEmpty()) {
            throw new IllegalArgumentException(LanguageManager.getMessageString("system.webhook.invalid-content-or-embeds"));
        }

        JSONObject json = new JSONObject();

        if (content != null) json.put("content", content);
        if (username != null) json.put("username", username);
        if (avatarUrl != null) json.put("avatar_url", avatarUrl);
        json.put("tts", false);

        if (!embeds.isEmpty()) {
            JSONArray embedArray = new JSONArray();
            for (EmbedObject embed : embeds) {
                JSONObject jsonEmbed = new JSONObject();

                if (embed.getTitle() != null) jsonEmbed.put("title", embed.getTitle());
                if (embed.getDescription() != null) jsonEmbed.put("description", embed.getDescription());
                if (embed.getUrl() != null) jsonEmbed.put("url", embed.getUrl());
                if (embed.getColor() != null) jsonEmbed.put("color", embed.getColor().getRGB() & 0xFFFFFF);
                if (embed.getTimestamp() != null) jsonEmbed.put("timestamp", embed.getTimestamp());

                if (embed.getFooter() != null) {
                    JSONObject footer = new JSONObject();
                    footer.put("text", embed.getFooter().getText());
                    if (embed.getFooter().getIconUrl() != null) footer.put("icon_url", embed.getFooter().getIconUrl());
                    jsonEmbed.put("footer", footer);
                }

                if (embed.getThumbnail() != null) {
                    JSONObject thumbnail = new JSONObject();
                    thumbnail.put("url", embed.getThumbnail().getUrl());
                    jsonEmbed.put("thumbnail", thumbnail);
                }

                if (embed.getImage() != null) {
                    JSONObject image = new JSONObject();
                    image.put("url", embed.getImage().getUrl());
                    jsonEmbed.put("image", image);
                }

                if (embed.getAuthor() != null) {
                    JSONObject author = new JSONObject();
                    author.put("name", embed.getAuthor().getName());
                    if (embed.getAuthor().getUrl() != null) author.put("url", embed.getAuthor().getUrl());
                    if (embed.getAuthor().getIconUrl() != null) author.put("icon_url", embed.getAuthor().getIconUrl());
                    jsonEmbed.put("author", author);
                }

                if (!embed.getFields().isEmpty()) {
                    JSONArray fieldsArray = new JSONArray();
                    for (EmbedObject.Field field : embed.getFields()) {
                        JSONObject jsonField = new JSONObject();
                        jsonField.put("name", field.getName());
                        jsonField.put("value", field.getValue());
                        jsonField.put("inline", field.isInline());
                        fieldsArray.put(jsonField);
                    }
                    jsonEmbed.put("fields", fieldsArray);
                }

                embedArray.put(jsonEmbed);
            }
            json.put("embeds", embedArray);
        }

        URL url;
        try {
            url = new URL(this.url);
        } catch (MalformedURLException e) {
            return;
        }

        HttpsURLConnection connection = (HttpsURLConnection) url.openConnection();

        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        connection.setRequestProperty("User-Agent", "Java-DiscordWebhook-BY-Neocle");
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");

        byte[] outputBytes = json.toString().getBytes("UTF-8");
        connection.setRequestProperty("Content-Length", String.valueOf(outputBytes.length));

        try (OutputStream outputStream = connection.getOutputStream()) {
            outputStream.write(outputBytes);
            outputStream.flush();
        }

        int responseCode = connection.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK && responseCode != HttpURLConnection.HTTP_NO_CONTENT) {
            InputStream errorStream = connection.getErrorStream();
            if (errorStream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(errorStream))) {
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        response.append(line);
                    }
                    throw new IOException(LanguageManager.getMessageString("system.webhook.error-response",
                            Map.of("response", response.toString())));
                }
            }
            throw new IOException(LanguageManager.getMessageString("system.webhook.http-error",
                    Map.of("code", String.valueOf(responseCode), "url", url.toString())));
        }

        connection.getInputStream().close();
        connection.disconnect();
    }

    public static class EmbedObject {
        private String title;
        private String description;
        private String url;
        private Color color;
        private Footer footer;
        private Thumbnail thumbnail;
        private Image image;
        private Author author;
        private String timestamp;
        private final List<Field> fields = new ArrayList<>();

        public EmbedObject setTitle(String title) {
            this.title = title;
            return this;
        }

        public EmbedObject setDescription(String description) {
            this.description = description;
            return this;
        }

        public EmbedObject setUrl(String url) {
            this.url = url;
            return this;
        }

        public EmbedObject setColor(String hexColor) {
            if (hexColor.startsWith("#")) {
                hexColor = hexColor.substring(1);
            }
            try {
                int color = Integer.parseInt(hexColor, 16);
                this.color = new Color(color);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(LanguageManager.getMessageString("system.webhook.invalid-hex-color",
                        Map.of("color", hexColor)), e);
            }
            return this;
        }

        public EmbedObject setFooter(String text, String iconUrl) {
            this.footer = new Footer(text, iconUrl);
            return this;
        }

        public EmbedObject setThumbnail(String url) {
            this.thumbnail = new Thumbnail(url);
            return this;
        }

        public EmbedObject setImage(String url) {
            this.image = new Image(url);
            return this;
        }

        public EmbedObject setAuthor(String name, String url, String iconUrl) {
            this.author = new Author(name, url, iconUrl);
            return this;
        }

        public EmbedObject addField(String name, String value, boolean inline) {
            this.fields.add(new Field(name, value, inline));
            return this;
        }

        public EmbedObject setTimestampNow() {
            this.timestamp = Instant.now().toString();
            return this;
        }

        public EmbedObject setTimestamp(String iso8601) {
            this.timestamp = iso8601;
            return this;
        }

        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getUrl() { return url; }
        public Color getColor() { return color; }
        public Footer getFooter() { return footer; }
        public Thumbnail getThumbnail() { return thumbnail; }
        public Image getImage() { return image; }
        public Author getAuthor() { return author; }
        public String getTimestamp() { return timestamp; }
        public List<Field> getFields() { return fields; }

        public static class Footer {
            private final String text;
            private final String iconUrl;

            public Footer(String text, String iconUrl) {
                this.text = text;
                this.iconUrl = iconUrl;
            }

            public String getText() { return text; }
            public String getIconUrl() { return iconUrl; }
        }

        public static class Thumbnail {
            private final String url;
            public Thumbnail(String url) { this.url = url; }
            public String getUrl() { return url; }
        }

        public static class Image {
            private final String url;
            public Image(String url) { this.url = url; }
            public String getUrl() { return url; }
        }

        public static class Author {
            private final String name;
            private final String url;
            private final String iconUrl;

            public Author(String name, String url, String iconUrl) {
                this.name = name;
                this.url = url;
                this.iconUrl = iconUrl;
            }

            public String getName() { return name; }
            public String getUrl() { return url; }
            public String getIconUrl() { return iconUrl; }
        }

        public static class Field {
            private final String name;
            private final String value;
            private final boolean inline;

            public Field(String name, String value, boolean inline) {
                this.name = name;
                this.value = value;
                this.inline = inline;
            }

            public String getName() { return name; }
            public String getValue() { return value; }
            public boolean isInline() { return inline; }
        }
    }
}