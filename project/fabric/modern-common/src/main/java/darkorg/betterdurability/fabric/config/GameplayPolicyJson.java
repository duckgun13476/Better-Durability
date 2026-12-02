package darkorg.betterdurability.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** JSON policy shared by modern Fabric adapters. Registry lookup belongs to the adapter. */
final class GameplayPolicyJson {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEFAULT_BLACKLIST =
            "minecraft:carrot_on_a_stick,minecraft:warped_fungus_on_a_stick";

    private GameplayPolicyJson() {}

    static String defaultJson() {
        return GSON.toJson(defaults());
    }

    record Parsed(double normalSpeed, double brokenSpeed, String blacklistIds, String serialized) {}

    static Parsed parse(String json) {
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) throw new IllegalArgumentException("Configuration root must be an object");

        JsonObject merged = defaults();
        merge(merged, parsed.getAsJsonObject());
        validateNumber(merged, "defaultItemDestroySpeed", 1.0);
        validateNumber(merged, "defaultItemBrokenDestroySpeed", 0.0);
        validateString(merged, "blacklist");

        JsonObject gameplay = merged.getAsJsonObject("gameplay");
        double defaultSpeed = gameplay.get("defaultItemDestroySpeed").getAsDouble();
        double brokenSpeed = gameplay.get("defaultItemBrokenDestroySpeed").getAsDouble();
        String blacklistIds = gameplay.get("blacklist").getAsString();

        // Normalize the payload to supported common settings. Optional-mod-specific legacy fields
        // are ignored and never become common defaults or compatibility behavior.
        JsonObject normalized = defaults();
        JsonObject normalizedGameplay = normalized.getAsJsonObject("gameplay");
        normalizedGameplay.addProperty("defaultItemDestroySpeed", defaultSpeed);
        normalizedGameplay.addProperty("defaultItemBrokenDestroySpeed", brokenSpeed);
        normalizedGameplay.addProperty("blacklist", blacklistIds);
        return new Parsed(defaultSpeed, brokenSpeed, blacklistIds, GSON.toJson(normalized));
    }

    private static void validateNumber(JsonObject root, String key, double minimum) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException(key + " must be numeric");
        }
        double number = value.getAsDouble();
        if (!Double.isFinite(number) || number < minimum) {
            throw new IllegalArgumentException(key + " is out of range");
        }
    }

    private static void validateString(JsonObject root, String key) {
        JsonElement value = root.getAsJsonObject("gameplay").get(key);
        if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException(key + " must be a string");
        }
    }

    private static void merge(JsonObject destination, JsonObject source) {
        for (var entry : source.entrySet()) {
            JsonElement current = destination.get(entry.getKey());
            JsonElement incoming = entry.getValue();
            if (current != null && current.isJsonObject() && incoming.isJsonObject()) {
                merge(current.getAsJsonObject(), incoming.getAsJsonObject());
            } else {
                destination.add(entry.getKey(), incoming.deepCopy());
            }
        }
    }

    private static JsonObject defaults() {
        JsonObject root = new JsonObject();
        JsonObject gameplay = new JsonObject();
        gameplay.addProperty("defaultItemDestroySpeed", 1.0);
        gameplay.addProperty("defaultItemBrokenDestroySpeed", 1.0);
        gameplay.addProperty("blacklist", DEFAULT_BLACKLIST);
        root.add("gameplay", gameplay);
        return root;
    }
}
