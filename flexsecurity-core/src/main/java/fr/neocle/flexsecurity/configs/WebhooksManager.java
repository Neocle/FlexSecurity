package fr.neocle.flexsecurity.configs;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.*;
import org.yaml.snakeyaml.representer.Representer;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class WebhooksManager {
    private static Logger logger;
    private static File configFile;
    private static Yaml yaml;
    private static Node rootNode;
    private static Map<String, Object> configData = new HashMap<>();

    private static final String DEFAULT_CONFIG = "webhooks.yml";

    public static void initialize(Logger logger, Path dataFolder) {
        WebhooksManager.logger = logger;
        configFile = new File(dataFolder.toFile(), DEFAULT_CONFIG);

        LoaderOptions loaderOptions = new LoaderOptions();
        loaderOptions.setProcessComments(true);

        DumperOptions dumperOptions = new DumperOptions();
        dumperOptions.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        dumperOptions.setPrettyFlow(true);
        dumperOptions.setWidth(Integer.MAX_VALUE);
        dumperOptions.setProcessComments(true);

        yaml = new Yaml(new Constructor(loaderOptions), new Representer(dumperOptions), dumperOptions, loaderOptions);

        ensureConfigExists();
        loadConfig();
    }

    private static void ensureConfigExists() {
        if (!configFile.exists()) {
            try (InputStream resourceStream = WebhooksManager.class.getClassLoader().getResourceAsStream(DEFAULT_CONFIG)) {
                if (resourceStream != null) {
                    Files.copy(resourceStream, configFile.toPath());
                } else {
                    logger.warning("Missing default config.yml. Contact plugin's developer.");
                }
            } catch (IOException e) {
                logger.severe("Failed to create config.yml: " + e.getMessage());
            }
        }
    }

    public static void loadConfig() {
        if (!configFile.exists()) {
            logger.warning("Config file not found: " + DEFAULT_CONFIG);
            return;
        }

        try (FileReader reader = new FileReader(configFile)) {
            rootNode = yaml.compose(reader);
            if (rootNode instanceof MappingNode mappingNode) {
                ensureDefaults(mappingNode);
                configData.clear();
                parseConfig(mappingNode, "");
            }
        } catch (IOException e) {
            logger.severe("Error loading config file: " + e.getMessage());
        }
    }

    private static void ensureDefaults(MappingNode root) {
        try (InputStream defaultStream = WebhooksManager.class.getClassLoader().getResourceAsStream(DEFAULT_CONFIG)) {
            if (defaultStream != null) {
                Node defaultRoot = yaml.compose(new InputStreamReader(defaultStream));
                if (defaultRoot instanceof MappingNode defaultMappingNode) {
                    boolean updated = mergeDefaults(root, defaultMappingNode);
                    if (updated) {
                        try (FileWriter writer = new FileWriter(configFile)) {
                            yaml.serialize(root, writer);
                        }
                    }
                }
            }
        } catch (IOException e) {
            logger.severe("Failed to check or update missing config keys: " + e.getMessage());
        }
    }

    private static boolean mergeDefaults(MappingNode target, MappingNode defaults) {
        boolean updated = false;
        Map<String, NodeTuple> targetMap = new HashMap<>();
        for (NodeTuple tuple : target.getValue()) {
            if (tuple.getKeyNode() instanceof ScalarNode keyNode) {
                targetMap.put(keyNode.getValue(), tuple);
            }
        }

        for (NodeTuple defaultTuple : defaults.getValue()) {
            if (defaultTuple.getKeyNode() instanceof ScalarNode defaultKeyNode) {
                String key = defaultKeyNode.getValue();
                if (!targetMap.containsKey(key)) {
                    target.getValue().add(defaultTuple);
                    updated = true;
                } else {
                    Node targetValue = targetMap.get(key).getValueNode();
                    Node defaultValue = defaultTuple.getValueNode();
                    if (targetValue instanceof MappingNode targetMapping && defaultValue instanceof MappingNode defaultMapping) {
                        updated |= mergeDefaults(targetMapping, defaultMapping);
                    }
                }
            }
        }
        return updated;
    }

    private static void parseConfig(MappingNode node, String parentKey) {
        for (NodeTuple tuple : node.getValue()) {
            if (tuple.getKeyNode() instanceof ScalarNode keyNode) {
                String key = parentKey.isEmpty() ? keyNode.getValue() : parentKey + "." + keyNode.getValue();
                Node valueNode = tuple.getValueNode();

                if (valueNode instanceof ScalarNode scalarNode) {
                    configData.put(key, scalarNode.getValue());
                } else if (valueNode instanceof MappingNode subNode) {
                    parseConfig(subNode, key);
                } else if (valueNode instanceof SequenceNode sequenceNode) {
                    List<String> listValues = new ArrayList<>();
                    for (Node listItem : sequenceNode.getValue()) {
                        if (listItem instanceof ScalarNode listItemNode) {
                            listValues.add(listItemNode.getValue());
                        }
                    }
                    configData.put(key, listValues);
                }
            }
        }
    }

    public static void reload() {
        configData.clear();
        loadConfig();
    }

    public static Object getConfigValue(String key) {
        return configData.getOrDefault(key, key);
    }

    public static String getString(String key) {
        Object value = getConfigValue(key);
        return value instanceof String ? (String) value : null;
    }

    public static boolean getBoolean(String key) {
        Object value = getConfigValue(key);
        if (value instanceof String strVal) {
            return Boolean.parseBoolean(strVal);
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> getMapList(String key) {
        Object value = getConfigValue(key);
        if (value instanceof List<?> list) {
            List<Map<String, Object>> mapList = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map<?, ?> itemMap) {
                    Map<String, Object> stringKeyMap = new HashMap<>();
                    for (Map.Entry<?, ?> entry : itemMap.entrySet()) {
                        stringKeyMap.put(entry.getKey().toString(), entry.getValue());
                    }
                    mapList.add(stringKeyMap);
                }
            }
            return mapList;
        }
        return null;
    }

    private static void setNestedValue(Map<String, Object> map, String key, Object value) {
        String[] parts = key.split("\\.", 2);

        if (parts.length == 1) {
            if (key.matches(".*\\d+$")) {
                String baseName = key.replaceAll("\\d+$", "");
                int index = Integer.parseInt(key.replaceAll("\\D", ""));

                @SuppressWarnings("unchecked")
                List<Object> list = (List<Object>) map.computeIfAbsent(baseName, k -> new ArrayList<>());

                while (list.size() <= index) {
                    list.add(new HashMap<String, Object>());
                }

                if (value instanceof String && list.get(index) instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> itemMap = (Map<String, Object>) list.get(index);
                    itemMap.put("value", value);
                } else {
                    list.set(index, value);
                }
            } else {
                map.put(key, value);
            }
        } else {
            String currentKey = parts[0];
            String remainingKey = parts[1];

            if (currentKey.matches(".*\\d+$")) {
                String baseName = currentKey.replaceAll("\\d+$", "");
                int index = Integer.parseInt(currentKey.replaceAll("\\D", ""));

                @SuppressWarnings("unchecked")
                List<Object> list = (List<Object>) map.computeIfAbsent(baseName, k -> new ArrayList<>());

                while (list.size() <= index) {
                    list.add(new HashMap<String, Object>());
                }

                @SuppressWarnings("unchecked")
                Map<String, Object> nestedMap = (Map<String, Object>) list.get(index);
                setNestedValue(nestedMap, remainingKey, value);
            } else {
                @SuppressWarnings("unchecked")
                Map<String, Object> nestedMap = (Map<String, Object>) map.computeIfAbsent(currentKey, k -> new HashMap<>());
                setNestedValue(nestedMap, remainingKey, value);
            }
        }
    }

    public static Map<String, Object> replacePlaceholdersInMap(Map<String, Object> map, Map<String, String> placeholders) {
        Map<String, Object> replaced = new HashMap<>();
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Object value = entry.getValue();
            if (value instanceof String str) {
                replaced.put(entry.getKey(), replacePlaceholders(str, placeholders));
            } else if (value instanceof Map<?, ?> nestedMap) {
                Map<String, Object> nested = new HashMap<>();
                for (Map.Entry<?, ?> nestedEntry : nestedMap.entrySet()) {
                    if (nestedEntry.getValue() instanceof String strVal) {
                        nested.put(nestedEntry.getKey().toString(), replacePlaceholders(strVal, placeholders));
                    } else {
                        nested.put(nestedEntry.getKey().toString(), nestedEntry.getValue());
                    }
                }
                replaced.put(entry.getKey(), nested);
            } else if (value instanceof List<?> list) {
                List<Object> newList = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof String strItem) {
                        newList.add(replacePlaceholders(strItem, placeholders));
                    } else if (item instanceof Map<?, ?> mapItem) {
                        Map<String, Object> newMapItem = new HashMap<>();
                        for (Map.Entry<?, ?> mapEntry : mapItem.entrySet()) {
                            if (mapEntry.getValue() instanceof String strVal) {
                                newMapItem.put(mapEntry.getKey().toString(), replacePlaceholders(strVal, placeholders));
                            } else {
                                newMapItem.put(mapEntry.getKey().toString(), mapEntry.getValue());
                            }
                        }
                        newList.add(newMapItem);
                    } else {
                        newList.add(item);
                    }
                }
                replaced.put(entry.getKey(), newList);
            } else {
                replaced.put(entry.getKey(), value);
            }
        }
        return replaced;
    }

    public static Map<String, Object> getSection(String sectionPath) {
        Object rawValue = getRawConfigValue(sectionPath);
        if (rawValue instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> section = (Map<String, Object>) rawValue;
            return section;
        }
        return new HashMap<>();
    }

    private static Object getRawConfigValue(String path) {
        if (rootNode instanceof MappingNode mappingNode) {
            return getValueFromNode(mappingNode, path.split("\\."));
        }
        return null;
    }

    private static Object getValueFromNode(MappingNode node, String[] pathParts) {
        if (pathParts.length == 0) {
            return convertNodeToObject(node);
        }

        String currentKey = pathParts[0];
        String[] remainingPath = java.util.Arrays.copyOfRange(pathParts, 1, pathParts.length);

        for (NodeTuple tuple : node.getValue()) {
            if (tuple.getKeyNode() instanceof ScalarNode keyNode && keyNode.getValue().equals(currentKey)) {
                Node valueNode = tuple.getValueNode();

                if (remainingPath.length == 0) {
                    return convertNodeToObject(valueNode);
                } else if (valueNode instanceof MappingNode mappingNode) {
                    return getValueFromNode(mappingNode, remainingPath);
                }
            }
        }

        return null;
    }

    private static Object convertNodeToObject(Node node) {
        if (node instanceof ScalarNode scalarNode) {
            return scalarNode.getValue();
        } else if (node instanceof MappingNode mappingNode) {
            Map<String, Object> map = new HashMap<>();
            for (NodeTuple tuple : mappingNode.getValue()) {
                if (tuple.getKeyNode() instanceof ScalarNode keyNode) {
                    map.put(keyNode.getValue(), convertNodeToObject(tuple.getValueNode()));
                }
            }
            return map;
        } else if (node instanceof SequenceNode sequenceNode) {
            List<Object> list = new ArrayList<>();
            for (Node item : sequenceNode.getValue()) {
                list.add(convertNodeToObject(item));
            }
            return list;
        }

        return null;
    }

    public static String replacePlaceholders(String text, Map<String, String> placeholders) {
        if (text == null || placeholders == null) return text;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return text;
    }

    public static int getConfigInt(String key) {
        return Integer.parseInt((String) WebhooksManager.getConfigValue(key));
    }

    public static boolean getConfigBool(String key) {
        return Boolean.parseBoolean((String) WebhooksManager.getConfigValue(key));
    }

    public static Map<String, Object> getConfig() {
        return configData;
    }
}
