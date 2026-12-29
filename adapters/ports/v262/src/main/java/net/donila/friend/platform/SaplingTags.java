package net.donila.friend.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class SaplingTags {
    // The vanilla data tag exists in 26.2 without a corresponding BlockTags field.
    public static final TagKey<Block> SAPLINGS = TagKey.create(Registries.BLOCK, Identifier.withDefaultNamespace("saplings"));

    private SaplingTags() {}
}
