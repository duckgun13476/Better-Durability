package darkorg.betterdurability.test;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;

final class TranslationKey {
    static boolean matches(Component component, String key) {
        return component instanceof TranslatableComponent t && key.equals(t.getKey());
    }
}
