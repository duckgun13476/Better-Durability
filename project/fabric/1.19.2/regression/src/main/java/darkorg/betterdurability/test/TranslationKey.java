package darkorg.betterdurability.test;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

final class TranslationKey {
    static boolean matches(Component component, String key) {
        return component.getContents() instanceof TranslatableContents t && key.equals(t.getKey());
    }
}
