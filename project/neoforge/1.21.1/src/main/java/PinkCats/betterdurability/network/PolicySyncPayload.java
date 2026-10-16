package PinkCats.betterdurability.network;

import PinkCats.betterdurability.BetterDurability;
import PinkCats.betterdurability.setup.ConfigurationHandler;
import PinkCats.betterdurability.util.VanillaDamageableType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record PolicySyncPayload(
        List<String> disabledCategories,
        List<String> disabledTypes,
        List<String> blacklistedItems,
        List<String> whitelistedItems,
        List<String> deployerConsumableItems,
        boolean protectEnchantedItems
) implements CustomPacketPayload {
    public static final Type<PolicySyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(BetterDurability.MOD_ID, "policy_sync")
    );
    private static final StreamCodec<RegistryFriendlyByteBuf, List<String>> STRING_LIST_CODEC =
            ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8);
    public static final StreamCodec<RegistryFriendlyByteBuf, PolicySyncPayload> STREAM_CODEC = StreamCodec.composite(
            STRING_LIST_CODEC, PolicySyncPayload::disabledCategories,
            STRING_LIST_CODEC, PolicySyncPayload::disabledTypes,
            STRING_LIST_CODEC, PolicySyncPayload::blacklistedItems,
            STRING_LIST_CODEC, PolicySyncPayload::whitelistedItems,
            STRING_LIST_CODEC, PolicySyncPayload::deployerConsumableItems,
            ByteBufCodecs.BOOL, PolicySyncPayload::protectEnchantedItems,
            PolicySyncPayload::new
    );

    public static PolicySyncPayload from(ConfigurationHandler.PolicySnapshot policy) {
        return new PolicySyncPayload(
                enumNames(policy.disabledCategories()),
                enumNames(policy.disabledTypes()),
                resourceNames(policy.blacklistedItems()),
                resourceNames(policy.whitelistedItems()),
                resourceNames(policy.deployerConsumableItems()),
                policy.protectEnchantedItems()
        );
    }

    public static void handle(PolicySyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ConfigurationHandler.applyRemotePolicy(payload.toPolicy()));
    }

    @Override
    public Type<PolicySyncPayload> type() {
        return TYPE;
    }

    private ConfigurationHandler.PolicySnapshot toPolicy() {
        return new ConfigurationHandler.PolicySnapshot(
                enumValues(VanillaDamageableType.Category.class, disabledCategories),
                enumValues(VanillaDamageableType.class, disabledTypes),
                resourceValues(blacklistedItems),
                resourceValues(whitelistedItems),
                resourceValues(deployerConsumableItems),
                protectEnchantedItems
        );
    }

    private static <T extends Enum<T>> List<String> enumNames(Set<T> values) {
        return values.stream().map(Enum::name).sorted().toList();
    }

    private static List<String> resourceNames(Set<ResourceLocation> values) {
        return values.stream().map(ResourceLocation::toString).sorted().toList();
    }

    private static <T extends Enum<T>> Set<T> enumValues(Class<T> type, List<String> names) {
        return names.stream().map(name -> Enum.valueOf(type, name)).collect(Collectors.toUnmodifiableSet());
    }

    private static Set<ResourceLocation> resourceValues(List<String> names) {
        return names.stream().map(ResourceLocation::parse).collect(Collectors.toUnmodifiableSet());
    }
}
