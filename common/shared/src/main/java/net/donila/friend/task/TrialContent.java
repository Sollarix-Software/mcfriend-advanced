package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Only trust a backport when its trial blocks are registered together. A vault alone
 * may belong to another mod's storage system. */
public final class TrialContent {
    private TrialContent() {}

    static boolean provider(String namespace, Predicate<ResourceLocation> registered) {
        return registered.test(ResourceIds.of(namespace, "trial_spawner"))
            && registered.test(ResourceIds.of(namespace, "vault"));
    }

    static boolean provider(String namespace) {
        return StructureBindings.nativeTrials() ? "minecraft".equals(namespace)
            : provider(namespace, BuiltInRegistries.BLOCK::containsKey);
    }

    static boolean trialKey(ResourceLocation key) {
        return "trial_chambers".equals(key.getPath()) && provider(key.getNamespace());
    }

    static StructureStart trials(ServerLevel level, BlockPos pos) {
        // A start's bounding box can include gaps between rooms. Require an actual piece.
        return StructureBindings.candidates(level, pos)
            .filter(key -> trialKey(key.location()))
            .map(key -> Buildings.building2(level, pos, key))
            .filter(java.util.Objects::nonNull).findFirst().orElse(null);
    }

    public static boolean hall(ServerLevel level, BlockPos pos) {
        return trials(level, pos) != null;
    }

    static boolean breeze(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        return "breeze".equals(id.getPath()) && provider(id.getNamespace());
    }

    public static boolean matches(BlockState state, boolean spawner) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getPath().equals(spawner ? "trial_spawner" : "vault") && provider(id.getNamespace());
    }

    public static Boolean active(BlockState state, boolean spawner) {
        return matches(state, spawner) ? active(serializedState(state, spawner), spawner) : null;
    }

    static Boolean active(String value, boolean spawner) {
        if (value == null) return null;
        if (spawner) {
            return switch (value) {
                case "active" -> true;
                case "inactive", "waiting_for_players", "waiting_for_reward_ejection", "ejecting_reward", "cooldown" -> false;
                default -> null;
            };
        }
        return switch (value) {
            case "unlocking" -> true;
            case "inactive", "active", "ejecting" -> false;
            default -> null;
        };
    }

    static String serializedState(BlockState state, boolean spawner) {
        Property<?> property = stateProperty(state.getProperties(), spawner);
        return property == null ? null : serializedValue(state, property);
    }

    static Property<?> stateProperty(Iterable<Property<?>> properties, boolean spawner) {
        String specific = spawner ? "trial_spawner_state" : "vault_state";
        Property<?> fallback = null;
        for (Property<?> property : properties) {
            if (specific.equals(property.getName())) return property;
            if ("state".equals(property.getName())) fallback = property;
        }
        return fallback;
    }

    static <T extends Comparable<T>> String serializedValue(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
