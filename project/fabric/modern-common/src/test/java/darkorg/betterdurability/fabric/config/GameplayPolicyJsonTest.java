package darkorg.betterdurability.fabric.config;

/** Run with the target's own Gson; no game or config directory is needed. */
public final class GameplayPolicyJsonTest {
    public static void main(String[] args) {
        var defaults = GameplayPolicyJson.parse("{}");
        require(defaults.normalSpeed() == 1.0 && defaults.brokenSpeed() == 1.0);
        require(defaults.serialized().equals(GameplayPolicyJson.defaultJson()));
        var custom = GameplayPolicyJson.parse("{\"gameplay\":{\"blacklist\":\"mod:x, mod:y\","
                + "\"defaultItemBrokenDestroySpeed\":0,\"ignored\":true}}");
        require(custom.normalSpeed() == 1 && custom.brokenSpeed() == 0);
        require(custom.blacklistIds().equals("mod:x, mod:y"));
        require(!custom.serialized().contains("ignored"));
        require(GameplayPolicyJson.parse(custom.serialized()).equals(custom));
        reject("[]");
        reject("{\"gameplay\":{\"defaultItemDestroySpeed\":0}}");
        reject("{\"gameplay\":{\"defaultItemBrokenDestroySpeed\":-1}}");
        reject("{\"gameplay\":{\"blacklist\":false}}");
    }

    private static void reject(String json) {
        try { GameplayPolicyJson.parse(json); }
        catch (IllegalArgumentException expected) { return; }
        throw new AssertionError(json);
    }

    private static void require(boolean passed) {
        if (!passed) throw new AssertionError();
    }
}
