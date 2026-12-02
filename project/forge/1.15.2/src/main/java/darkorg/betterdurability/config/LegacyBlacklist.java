package darkorg.betterdurability.config;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Parse once per policy update; durability and tooltip queries use exact registry ids. */
public final class LegacyBlacklist {
    public static final String DEFAULT_IDS = "minecraft:carrot_on_a_stick";
    static final Set<ResourceLocation> DEFAULT = parse(DEFAULT_IDS);
    private LegacyBlacklist() {}
    static Set<ResourceLocation> parse(String raw) {
        Set<ResourceLocation> ids = new HashSet<>();
        for (String entry : raw.split(",")) {
            String id = entry.replaceAll("\\s+", "");
            if (id.isEmpty()) continue;
            ResourceLocation key = ResourceLocation.tryCreate(id);
            if (key != null) ids.add(key);
        }
        return Collections.unmodifiableSet(ids);
    }
    public static boolean protects(Item item) {
        return PolicyConfig.get("gameplay.enabled", true) && !PolicyConfig.isBlacklisted(item);
    }
}
